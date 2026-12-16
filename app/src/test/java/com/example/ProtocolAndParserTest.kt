package com.example

import com.example.crypto.HmacSigner
import com.example.model.PairedPc
import com.example.model.PairingJsonParser
import com.example.network.FingerUnlockApiClient
import com.example.network.PingResult
import com.example.network.UnlockResult
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProtocolAndParserTest {

    private val sampleSecret = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef"

    @Test
    fun `hmac signer produces exact lowercase sha256 hex digest`() {
        // Test vector:
        // key = "0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef" (UTF-8)
        // message = "phone-7a9c2e1b:deadbeef:1734380000"
        val signature = HmacSigner.signUnlockRequest(
            deviceId = "phone-7a9c2e1b",
            nonce = "deadbeef",
            timestampSeconds = 1734380000L,
            secret = sampleSecret,
        )
        assertEquals(64, signature.length)
        assertEquals(signature.lowercase(), signature)
        assertEquals(
            "26ca10ba6de3eae5262383a50c0a285d5700d537f8352f61a22a6e6c412b8aef",
            signature,
        )
    }

    @Test
    fun `pairing json parser validates exact schema`() {
        val validJson = """
            {
              "pcName": "WORKSTATION-PC",
              "host": "192.168.1.45",
              "port": 59421,
              "deviceId": "phone-7a9c2e1b",
              "secret": "$sampleSecret"
            }
        """.trimIndent()

        val result = PairingJsonParser.parseAndValidate(validJson)
        assertTrue(result is PairingJsonParser.ParseResult.Valid)
        val payload = (result as PairingJsonParser.ParseResult.Valid).payload
        assertEquals("WORKSTATION-PC", payload.pcName)
        assertEquals("192.168.1.45", payload.host)
        assertEquals(59421, payload.port)
        assertEquals("phone-7a9c2e1b", payload.deviceId)
        assertEquals(sampleSecret, payload.secret)

        val upperSecret = sampleSecret.uppercase()
        val upperResult = PairingJsonParser.parseAndValidate(
            validJson.replace(sampleSecret, upperSecret),
        ) as PairingJsonParser.ParseResult.Valid
        assertEquals(upperSecret, upperResult.payload.secret)
    }

    @Test
    fun `pairing json parser rejects invalid secret and invalid port`() {
        val badSecretJson = """
            {
              "pcName": "WORKSTATION-PC",
              "host": "192.168.1.45",
              "port": 59421,
              "deviceId": "phone-7a9c2e1b",
              "secret": "short-secret"
            }
        """.trimIndent()
        assertTrue(PairingJsonParser.parseAndValidate(badSecretJson) is PairingJsonParser.ParseResult.Invalid)

        val badPortJson = """
            {
              "pcName": "WORKSTATION-PC",
              "host": "192.168.1.45",
              "port": 70000,
              "deviceId": "phone-7a9c2e1b",
              "secret": "$sampleSecret"
            }
        """.trimIndent()
        assertTrue(PairingJsonParser.parseAndValidate(badPortJson) is PairingJsonParser.ParseResult.Invalid)
    }

    @Test
    fun `api client completes ping challenge sign and unlock flow`() = runTest {
        val capturedBodies = mutableMapOf<String, String>()
        val fixedTimestamp = 1734380000L
        val expectedSignature = HmacSigner.signUnlockRequest(
            deviceId = "phone-7a9c2e1b",
            nonce = "abc123nonce",
            timestampSeconds = fixedTimestamp,
            secret = sampleSecret,
        )

        val fakeClient = OkHttpClient.Builder()
            .addInterceptor(Interceptor { chain ->
                val req = chain.request()
                val path = req.url.encodedPath
                val bodyBuffer = Buffer()
                req.body?.writeTo(bodyBuffer)
                capturedBodies[path] = bodyBuffer.readUtf8()

                val jsonMediaType = "application/json".toMediaType()
                val (code, respBody) = when (path) {
                    "/ping" -> 200 to """{"ok":true}"""
                    "/challenge" -> 200 to """{"ok":true,"nonce":"abc123nonce","expiresInSec":20}"""
                    "/unlock" -> 200 to """{"ok":true,"unlocked":true}"""
                    else -> 404 to """{"ok":false}"""
                }
                Response.Builder()
                    .request(req)
                    .protocol(Protocol.HTTP_1_1)
                    .code(code)
                    .message("OK")
                    .body(respBody.toResponseBody(jsonMediaType))
                    .build()
            })
            .build()

        val apiClient = FingerUnlockApiClient(
            client = fakeClient,
            unixSecondsProvider = { fixedTimestamp },
        )
        val pc = PairedPc(
            pcName = "WORKSTATION-PC",
            host = "192.168.1.45",
            port = 59421,
            deviceId = "phone-7a9c2e1b",
            secret = sampleSecret,
        )

        val pingResult = apiClient.ping(pc.host, pc.port)
        assertTrue(pingResult is PingResult.Reachable)

        val unlockResult = apiClient.unlock(pc)
        assertTrue(unlockResult is UnlockResult.Success)
        assertEquals("PC Unlocked", (unlockResult as UnlockResult.Success).message)
        assertEquals("{}", capturedBodies["/challenge"])
        val unlockJson = capturedBodies["/unlock"].orEmpty()
        assertTrue(unlockJson.contains("\"deviceId\":\"phone-7a9c2e1b\""))
        assertTrue(unlockJson.contains("\"nonce\":\"abc123nonce\""))
        assertTrue(unlockJson.contains("\"timestamp\":1734380000"))
        assertTrue(unlockJson.contains("\"signature\":\"$expectedSignature\""))
    }

    @Test
    fun `api client maps 401 and 409 error codes cleanly`() = runTest {
        fun clientReturning(code: Int): FingerUnlockApiClient {
            val okHttp = OkHttpClient.Builder()
                .addInterceptor(Interceptor { chain ->
                    val req = chain.request()
                    val jsonMediaType = "application/json".toMediaType()
                    val (respCode, body) = if (req.url.encodedPath == "/challenge") {
                        200 to """{"ok":true,"nonce":"n1","expiresInSec":20}"""
                    } else {
                        code to """{"ok":false}"""
                    }
                    Response.Builder()
                        .request(req)
                        .protocol(Protocol.HTTP_1_1)
                        .code(respCode)
                        .message("ERR")
                        .body(body.toResponseBody(jsonMediaType))
                        .build()
                })
                .build()
            return FingerUnlockApiClient(okHttp)
        }

        val pc = PairedPc("WORKSTATION-PC", "192.168.1.45", 59421, "phone-7a9c2e1b", sampleSecret)
        val unauth = clientReturning(401).unlock(pc) as UnlockResult.Failure
        assertEquals("Invalid signature or expired nonce — re-pair PC if keys changed", unauth.message)

        val notLocked = clientReturning(409).unlock(pc) as UnlockResult.Failure
        assertEquals("PC is not on the lock screen (press Win + L on your PC first)", notLocked.message)

        val serviceUnavail = clientReturning(503).unlock(pc) as UnlockResult.Failure
        assertEquals("PC is not on the lock screen (press Win + L on your PC first)", serviceUnavail.message)
    }
}
