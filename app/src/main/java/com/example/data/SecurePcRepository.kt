package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import com.example.model.PairedPc
import com.example.model.PairingPayload
import com.example.model.UnlockHistoryEntry
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.IOException
import java.security.GeneralSecurityException
import java.util.UUID

class SecurePcRepository(
    private val prefs: SharedPreferences,
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val pcListType = Types.newParameterizedType(List::class.java, PairedPc::class.java)
    private val pcListAdapter = moshi.adapter<List<PairedPc>>(pcListType)

    private val historyListType =
        Types.newParameterizedType(List::class.java, UnlockHistoryEntry::class.java)
    private val historyListAdapter = moshi.adapter<List<UnlockHistoryEntry>>(historyListType)

    private val _pairedPcs = MutableStateFlow(loadPcs())
    val pairedPcs: StateFlow<List<PairedPc>> = _pairedPcs.asStateFlow()

    private val _history = MutableStateFlow(loadHistory())
    val history: StateFlow<List<UnlockHistoryEntry>> = _history.asStateFlow()

    fun savePairedPc(payload: PairingPayload): PairedPc {
        val newPc = PairedPc(
            pcName = payload.pcName,
            host = payload.host,
            port = payload.port,
            deviceId = payload.deviceId,
            secret = payload.secret,
            pairedAtEpochMs = System.currentTimeMillis(),
        )
        val updated = _pairedPcs.value
            .filterNot { it.deviceId == newPc.deviceId }
            .toMutableList()
            .apply { add(0, newPc) }

        persistPcs(updated)
        _pairedPcs.value = updated
        return newPc
    }

    fun updatePcEndpoint(deviceId: String, host: String, port: Int): PairedPc? {
        val cleanHost = host.trim()
        if (cleanHost.isEmpty() || cleanHost.contains("://") || cleanHost.any { it.isWhitespace() } || cleanHost.contains("/")) {
            return null
        }
        if (port !in 1..65535) return null

        var updatedPc: PairedPc? = null
        val updatedList = _pairedPcs.value.map { pc ->
            if (pc.deviceId == deviceId) {
                pc.copy(host = cleanHost, port = port).also { updatedPc = it }
            } else {
                pc
            }
        }
        if (updatedPc != null) {
            persistPcs(updatedList)
            _pairedPcs.value = updatedList
        }
        return updatedPc
    }

    fun removePairedPc(deviceId: String) {
        val updated = _pairedPcs.value.filterNot { it.deviceId == deviceId }
        persistPcs(updated)
        _pairedPcs.value = updated
    }

    fun recordUnlockAttempt(
        pc: PairedPc,
        success: Boolean,
        message: String,
    ) {
        val entry = UnlockHistoryEntry(
            id = UUID.randomUUID().toString(),
            timestampMs = System.currentTimeMillis(),
            pcName = pc.pcName,
            host = pc.host,
            port = pc.port,
            success = success,
            message = message,
        )
        val updated = (listOf(entry) + _history.value).take(MAX_HISTORY_ENTRIES)
        persistHistory(updated)
        _history.value = updated
    }

    fun clearHistory() {
        persistHistory(emptyList())
        _history.value = emptyList()
    }

    private fun loadPcs(): List<PairedPc> {
        val json = prefs.getString(KEY_PAIRED_PCS, null) ?: return emptyList()
        return try {
            pcListAdapter.fromJson(json).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistPcs(pcs: List<PairedPc>) {
        prefs.edit().putString(KEY_PAIRED_PCS, pcListAdapter.toJson(pcs)).apply()
    }

    private fun loadHistory(): List<UnlockHistoryEntry> {
        val json = prefs.getString(KEY_UNLOCK_HISTORY, null) ?: return emptyList()
        return try {
            historyListAdapter.fromJson(json).orEmpty()
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistHistory(entries: List<UnlockHistoryEntry>) {
        prefs.edit().putString(KEY_UNLOCK_HISTORY, historyListAdapter.toJson(entries)).apply()
    }

    companion object {
        private const val PREFS_FILE_NAME = "finger_unlock_secure_prefs"
        private const val KEY_PAIRED_PCS = "paired_pcs_json"
        private const val KEY_UNLOCK_HISTORY = "unlock_history_json"
        private const val MAX_HISTORY_ENTRIES = 100

        fun createEncrypted(context: Context): SecurePcRepository {
            val appContext = context.applicationContext
            return try {
                SecurePcRepository(buildEncryptedPrefs(appContext))
            } catch (_: GeneralSecurityException) {
                appContext.deleteSharedPreferences(PREFS_FILE_NAME)
                SecurePcRepository(buildEncryptedPrefs(appContext))
            } catch (_: IOException) {
                appContext.deleteSharedPreferences(PREFS_FILE_NAME)
                SecurePcRepository(buildEncryptedPrefs(appContext))
            }
        }

        private fun buildEncryptedPrefs(appContext: Context): SharedPreferences {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()

            return EncryptedSharedPreferences.create(
                appContext,
                PREFS_FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
            )
        }
    }
}
