package com.example.model

import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class PairedPc(
    val pcName: String,
    val host: String,
    val port: Int,
    val deviceId: String,
    val secret: String,
    val pairedAtEpochMs: Long = System.currentTimeMillis(),
)

@JsonClass(generateAdapter = true)
data class PairingPayload(
    val pcName: String,
    val host: String,
    val port: Int,
    val deviceId: String,
    val secret: String,
)

@JsonClass(generateAdapter = true)
data class UnlockHistoryEntry(
    val id: String,
    val timestampMs: Long,
    val pcName: String,
    val host: String,
    val port: Int,
    val success: Boolean,
    val message: String,
)

sealed interface ReachabilityStatus {
    data object Unknown : ReachabilityStatus
    data object Checking : ReachabilityStatus
    data class Online(val latencyMs: Long) : ReachabilityStatus
    data class Offline(val reason: String) : ReachabilityStatus
}

sealed interface UnlockStatusBanner {
    val deviceId: String
    val pcName: String

    data class Unlocking(
        override val deviceId: String,
        override val pcName: String,
    ) : UnlockStatusBanner

    data class Success(
        override val deviceId: String,
        override val pcName: String,
        val message: String,
    ) : UnlockStatusBanner

    data class Error(
        override val deviceId: String,
        override val pcName: String,
        val message: String,
    ) : UnlockStatusBanner
}
