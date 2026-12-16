package com.example.model

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object PairingJsonParser {
    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val adapter = moshi.adapter(PairingPayload::class.java)
    private val hexRegex = Regex("^[0-9a-fA-F]{64}$")

    sealed interface ParseResult {
        data class Valid(val payload: PairingPayload) : ParseResult
        data class Invalid(val reason: String) : ParseResult
    }

    fun parseAndValidate(rawJson: String): ParseResult {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            return ParseResult.Invalid("Pairing JSON cannot be empty.")
        }

        val payload = try {
            adapter.fromJson(trimmed)
        } catch (e: Exception) {
            return ParseResult.Invalid("Invalid JSON format: ${e.message ?: "could not parse"}")
        } ?: return ParseResult.Invalid("Could not parse pairing JSON.")

        val pcName = payload.pcName.trim()
        val host = payload.host.trim()
        val deviceId = payload.deviceId.trim()
        val secret = payload.secret.trim()

        if (pcName.isEmpty()) {
            return ParseResult.Invalid("Missing required field: pcName.")
        }
        if (host.isEmpty() || host.contains("://") || host.any { it.isWhitespace() } || host.contains("/")) {
            return ParseResult.Invalid("Invalid host IP or hostname.")
        }
        if (payload.port !in 1..65535) {
            return ParseResult.Invalid("Port must be between 1 and 65535.")
        }
        if (deviceId.isEmpty()) {
            return ParseResult.Invalid("Missing required field: deviceId.")
        }
        if (!hexRegex.matches(secret)) {
            return ParseResult.Invalid("Secret must be a 64-character hexadecimal string.")
        }

        return ParseResult.Valid(
            PairingPayload(
                pcName = pcName,
                host = host,
                port = payload.port,
                deviceId = deviceId,
                secret = secret,
            )
        )
    }
}
