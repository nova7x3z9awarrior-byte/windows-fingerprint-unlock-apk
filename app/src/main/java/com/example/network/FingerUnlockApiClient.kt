package com.example.network

import com.example.crypto.HmacSigner
import com.example.model.PairedPc
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.util.concurrent.TimeUnit

@JsonClass(generateAdapter = true)
data class ChallengeResponse(
    val ok: Boolean = false,
    val nonce: String? = null,
    val expiresInSec: Int? = null,
)

@JsonClass(generateAdapter = true)
data class UnlockRequestBody(
    val deviceId: String,
    val nonce: String,
    val timestamp: Long,
    val signature: String,
)

@JsonClass(generateAdapter = true)
data class UnlockResponseBody(
    val ok: Boolean = false,
    val unlocked: Boolean = false,
    val error: String? = null,
)

sealed interface PingResult {
    data class Reachable(val latencyMs: Long) : PingResult
    data class Unreachable(val reason: String) : PingResult
}

sealed interface UnlockResult {
    data class Success(val message: String) : UnlockResult
    data class Failure(val message: String) : UnlockResult
}

class FingerUnlockApiClient(
    private val client: OkHttpClient = defaultClient(),
    private val unixSecondsProvider: () -> Long = { System.currentTimeMillis() / 1000L },
) {
    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
    private val challengeAdapter = moshi.adapter(ChallengeResponse::class.java)
    private val unlockRequestAdapter = moshi.adapter(UnlockRequestBody::class.java)
    private val unlockResponseAdapter = moshi.adapter(UnlockResponseBody::class.java)
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun ping(host: String, port: Int): PingResult = withContext(Dispatchers.IO) {
        val url = "${baseUrl(host, port)}/ping"
        val request = Request.Builder()
            .url(url)
            .get()
            .build()

        val startNanos = System.nanoTime()
        try {
            client.newCall(request).execute().use { response ->
                val elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos)
                if (response.isSuccessful) {
                    PingResult.Reachable(latencyMs = elapsedMs.coerceAtLeast(1L))
                } else {
                    PingResult.Unreachable("HTTP ${response.code}")
                }
            }
        } catch (e: IOException) {
            PingResult.Unreachable(
                "Cannot reach PC on Wi-Fi. Check that phone and PC are on the same Wi-Fi and port $port is open."
            )
        } catch (e: Exception) {
            PingResult.Unreachable(e.message ?: "Connection failed")
        }
    }

    suspend fun unlock(pc: PairedPc): UnlockResult = withContext(Dispatchers.IO) {
        val base = baseUrl(pc.host, pc.port)

        // Step 2: Request single-use challenge nonce
        val challengeRequest = Request.Builder()
            .url("$base/challenge")
            .post("{}".toRequestBody(jsonMediaType))
            .build()

        val nonce: String = try {
            client.newCall(challengeRequest).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UnlockResult.Failure(mapHttpError(response.code, pc.port))
                }
                val bodyString = response.body?.string().orEmpty()
                val challenge = try {
                    challengeAdapter.fromJson(bodyString)
                } catch (_: Exception) {
                    null
                }
                if (challenge == null || !challenge.ok || challenge.nonce.isNullOrBlank()) {
                    return@withContext UnlockResult.Failure(
                        "Invalid challenge response from PC."
                    )
                }
                challenge.nonce
            }
        } catch (_: IOException) {
            return@withContext UnlockResult.Failure(unreachableMessage(pc.port))
        } catch (e: Exception) {
            return@withContext UnlockResult.Failure(e.message ?: unreachableMessage(pc.port))
        }

        // Step 3: Compute HMAC-SHA256 signature
        val timestampSeconds = unixSecondsProvider()
        val signature = HmacSigner.signUnlockRequest(
            deviceId = pc.deviceId,
            nonce = nonce,
            timestampSeconds = timestampSeconds,
            secret = pc.secret,
        )

        // Step 4: Send signed unlock packet
        val unlockPayloadJson = unlockRequestAdapter.toJson(
            UnlockRequestBody(
                deviceId = pc.deviceId,
                nonce = nonce,
                timestamp = timestampSeconds,
                signature = signature,
            )
        )
        val unlockRequest = Request.Builder()
            .url("$base/unlock")
            .post(unlockPayloadJson.toRequestBody(jsonMediaType))
            .build()

        try {
            client.newCall(unlockRequest).execute().use { response ->
                val code = response.code
                val bodyString = response.body?.string().orEmpty()
                if (code == 200) {
                    val parsed = try {
                        unlockResponseAdapter.fromJson(bodyString)
                    } catch (_: Exception) {
                        null
                    }
                    if (parsed == null || (parsed.ok && parsed.unlocked)) {
                        UnlockResult.Success("PC Unlocked")
                    } else {
                        UnlockResult.Failure(parsed.error ?: "PC declined unlock request.")
                    }
                } else {
                    UnlockResult.Failure(mapHttpError(code, pc.port))
                }
            }
        } catch (_: IOException) {
            UnlockResult.Failure(unreachableMessage(pc.port))
        } catch (e: Exception) {
            UnlockResult.Failure(e.message ?: unreachableMessage(pc.port))
        }
    }

    private fun mapHttpError(code: Int, port: Int): String = when (code) {
        401 -> "Invalid signature or expired nonce — re-pair PC if keys changed"
        409, 503 -> "PC is not on the lock screen (press Win + L on your PC first)"
        else -> "Unexpected response from PC (HTTP $code) on port $port."
    }

    private fun unreachableMessage(port: Int): String =
        "Cannot reach PC on Wi-Fi. Check that phone and PC are on the same Wi-Fi and port $port is open."

    private fun baseUrl(host: String, port: Int): String {
        val cleanHost = if (host.contains(":") && !host.startsWith("[")) "[$host]" else host
        return "http://$cleanHost:$port"
    }

    companion object {
        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(4, TimeUnit.SECONDS)
            .readTimeout(4, TimeUnit.SECONDS)
            .writeTimeout(4, TimeUnit.SECONDS)
            .callTimeout(4, TimeUnit.SECONDS)
            .build()
    }
}
