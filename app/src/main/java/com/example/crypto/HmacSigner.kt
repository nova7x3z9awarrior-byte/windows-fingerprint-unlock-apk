package com.example.crypto

import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

object HmacSigner {
    private val HEX_CHARS = "0123456789abcdef".toCharArray()

    fun signUnlockRequest(
        deviceId: String,
        nonce: String,
        timestampSeconds: Long,
        secret: String,
    ): String {
        val message = "$deviceId:$nonce:$timestampSeconds"
        val mac = Mac.getInstance("HmacSHA256")
        val keySpec = SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256")
        mac.init(keySpec)
        val digest = mac.doFinal(message.toByteArray(Charsets.UTF_8))
        return toLowerHex(digest)
    }

    internal fun toLowerHex(bytes: ByteArray): String {
        val chars = CharArray(bytes.size * 2)
        for (i in bytes.indices) {
            val v = bytes[i].toInt() and 0xFF
            chars[i * 2] = HEX_CHARS[v ushr 4]
            chars[i * 2 + 1] = HEX_CHARS[v and 0x0F]
        }
        return String(chars)
    }
}
