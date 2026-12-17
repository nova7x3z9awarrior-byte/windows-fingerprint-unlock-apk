package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.SecurePcRepository
import com.example.model.PairedPc
import com.example.model.PairingJsonParser
import com.example.model.PairingPayload
import com.example.model.ReachabilityStatus
import com.example.model.UnlockHistoryEntry
import com.example.model.UnlockStatusBanner
import com.example.network.FingerUnlockApiClient
import com.example.network.PingResult
import com.example.network.UnlockResult
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PairingUiState(
    val rawJson: String = "",
    val parsedPayload: PairingPayload? = null,
    val validationError: String? = null,
    val pingStatus: ReachabilityStatus = ReachabilityStatus.Unknown,
    val isSaving: Boolean = false,
)

data class InAppToast(
    val message: String,
    val isSuccess: Boolean,
)

class FingerUnlockViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = SecurePcRepository.createEncrypted(application)
    private val apiClient = FingerUnlockApiClient()

    val pairedPcs: StateFlow<List<PairedPc>> = repository.pairedPcs
    val history: StateFlow<List<UnlockHistoryEntry>> = repository.history

    private val _reachabilityMap = MutableStateFlow<Map<String, ReachabilityStatus>>(emptyMap())
    val reachabilityMap: StateFlow<Map<String, ReachabilityStatus>> = _reachabilityMap.asStateFlow()

    private val _unlockingDeviceIds = MutableStateFlow<Set<String>>(emptySet())
    val unlockingDeviceIds: StateFlow<Set<String>> = _unlockingDeviceIds.asStateFlow()

    private val _toast = MutableStateFlow<InAppToast?>(null)
    val toast: StateFlow<InAppToast?> = _toast.asStateFlow()

    private val _pairingState = MutableStateFlow(PairingUiState())
    val pairingState: StateFlow<PairingUiState> = _pairingState.asStateFlow()

    private val _activityFilter = MutableStateFlow("all") // "all" | "unlocked" | "failed"
    val activityFilter: StateFlow<String> = _activityFilter.asStateFlow()

    private val _hapticSuccessEvents = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val hapticSuccessEvents: SharedFlow<Unit> = _hapticSuccessEvents.asSharedFlow()

    init {
        refreshAllReachability()
    }

    fun setActivityFilter(filter: String) {
        _activityFilter.value = filter
    }

    fun refreshAllReachability() {
        val pcs = pairedPcs.value
        if (pcs.isEmpty()) {
            _toast.value = InAppToast("No paired PC to refresh", false)
            return
        }
        pcs.forEach { pc ->
            testConnection(pc)
        }
    }

    fun testConnection(pc: PairedPc) {
        viewModelScope.launch {
            _reachabilityMap.update { it + (pc.deviceId to ReachabilityStatus.Checking) }
            val result = apiClient.ping(pc.host, pc.port)
            val status = when (result) {
                is PingResult.Reachable -> {
                    _toast.value = InAppToast("Connection OK (${result.latencyMs}ms)", true)
                    ReachabilityStatus.Online(result.latencyMs)
                }
                is PingResult.Unreachable -> {
                    _toast.value = InAppToast("Timeout: Check Wi-Fi & port ${pc.port}", false)
                    ReachabilityStatus.Offline(result.reason)
                }
            }
            _reachabilityMap.update { it + (pc.deviceId to status) }
        }
    }

    /**
     * Must ONLY be called inside BiometricPrompt.AuthenticationCallback.onAuthenticationSucceeded.
     */
    fun executeUnlockAfterBiometric(pc: PairedPc) {
        if (_unlockingDeviceIds.value.contains(pc.deviceId)) return

        viewModelScope.launch {
            _unlockingDeviceIds.update { it + pc.deviceId }
            try {
                when (val result = apiClient.unlock(pc)) {
                    is UnlockResult.Success -> {
                        _toast.value = InAppToast("PC Unlocked via Fingerprint", true)
                        repository.recordUnlockAttempt(
                            pc = pc,
                            success = true,
                            message = result.message,
                        )
                        _hapticSuccessEvents.tryEmit(Unit)
                        testConnection(pc)
                    }

                    is UnlockResult.Failure -> {
                        _toast.value = InAppToast(result.message, false)
                        repository.recordUnlockAttempt(
                            pc = pc,
                            success = false,
                            message = result.message,
                        )
                    }
                }
            } finally {
                _unlockingDeviceIds.update { it - pc.deviceId }
            }
        }
    }

    fun onBiometricError(pc: PairedPc, message: String, isUserCancellation: Boolean) {
        if (!isUserCancellation) {
            _toast.value = InAppToast("Fingerprint failed: $message", false)
            repository.recordUnlockAttempt(
                pc = pc,
                success = false,
                message = "Fingerprint verification failed: $message",
            )
        }
    }

    fun dismissToast() {
        _toast.value = null
    }

    fun updatePcEndpoint(deviceId: String, host: String, port: Int): Boolean {
        val updated = repository.updatePcEndpoint(deviceId, host, port) ?: return false
        _toast.value = InAppToast("Endpoint updated: $host:$port", true)
        testConnection(updated)
        return true
    }

    fun unpairPc(pc: PairedPc) {
        repository.removePairedPc(pc.deviceId)
        _reachabilityMap.update { it - pc.deviceId }
        _unlockingDeviceIds.update { it - pc.deviceId }
        _toast.value = InAppToast("PC unpaired", false)
    }

    fun resetPairingState() {
        _pairingState.value = PairingUiState()
    }

    fun updatePairingJsonInput(rawJson: String) {
        if (rawJson.isBlank()) {
            _pairingState.value = PairingUiState(rawJson = rawJson)
            return
        }
        when (val result = PairingJsonParser.parseAndValidate(rawJson)) {
            is PairingJsonParser.ParseResult.Valid -> {
                _pairingState.value = PairingUiState(
                    rawJson = rawJson,
                    parsedPayload = result.payload,
                    validationError = null,
                    pingStatus = ReachabilityStatus.Unknown,
                )
            }

            is PairingJsonParser.ParseResult.Invalid -> {
                _pairingState.value = PairingUiState(
                    rawJson = rawJson,
                    parsedPayload = null,
                    validationError = result.reason,
                    pingStatus = ReachabilityStatus.Unknown,
                )
            }
        }
    }

    fun onQrCodeScanned(rawValue: String): Boolean {
        return when (val result = PairingJsonParser.parseAndValidate(rawValue)) {
            is PairingJsonParser.ParseResult.Valid -> {
                _pairingState.value = PairingUiState(
                    rawJson = rawValue,
                    parsedPayload = result.payload,
                    validationError = null,
                    pingStatus = ReachabilityStatus.Unknown,
                )
                pingPairingTarget()
                true
            }

            is PairingJsonParser.ParseResult.Invalid -> {
                _pairingState.update {
                    it.copy(
                        parsedPayload = null,
                        validationError = "QR code is not a valid FingerUnlock pairing payload: ${result.reason}",
                    )
                }
                false
            }
        }
    }

    fun pingPairingTarget() {
        val payload = _pairingState.value.parsedPayload ?: return
        viewModelScope.launch {
            _pairingState.update { it.copy(pingStatus = ReachabilityStatus.Checking) }
            val result = apiClient.ping(payload.host, payload.port)
            val status = when (result) {
                is PingResult.Reachable -> ReachabilityStatus.Online(result.latencyMs)
                is PingResult.Unreachable -> ReachabilityStatus.Offline(result.reason)
            }
            _pairingState.update { it.copy(pingStatus = status) }
        }
    }

    fun testAndSavePairedPc(onSaved: () -> Unit) {
        val payload = _pairingState.value.parsedPayload ?: return
        viewModelScope.launch {
            _pairingState.update {
                it.copy(isSaving = true, pingStatus = ReachabilityStatus.Checking)
            }
            when (val result = apiClient.ping(payload.host, payload.port)) {
                is PingResult.Reachable -> {
                    val saved = repository.savePairedPc(payload)
                    _reachabilityMap.update {
                        it + (saved.deviceId to ReachabilityStatus.Online(result.latencyMs))
                    }
                    _pairingState.value = PairingUiState()
                    _toast.value = InAppToast("Paired with ${saved.pcName}", true)
                    onSaved()
                }

                is PingResult.Unreachable -> {
                    _pairingState.update {
                        it.copy(
                            isSaving = false,
                            pingStatus = ReachabilityStatus.Offline(result.reason),
                        )
                    }
                }
            }
        }
    }

    fun savePairedPcWithoutPing(onSaved: () -> Unit) {
        val payload = _pairingState.value.parsedPayload ?: return
        val saved = repository.savePairedPc(payload)
        _pairingState.value = PairingUiState()
        _toast.value = InAppToast("Connected to ${saved.pcName}", true)
        testConnection(saved)
        onSaved()
    }

    fun clearHistory() {
        repository.clearHistory()
        _toast.value = InAppToast("Activity cleared", false)
    }
}
