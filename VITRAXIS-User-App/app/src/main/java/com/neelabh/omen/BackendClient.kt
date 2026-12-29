package com.neelabh.omen

import android.content.Context
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/** All public-app AI traffic goes through the VITRAXIS Cloudflare Worker. No provider key is stored on-device. */
object BackendClient {
    private val base: String get() = BuildConfig.VITRAXIS_BACKEND_URL.trim().trimEnd('/')
    fun isConfigured(): Boolean = base.startsWith("https://") && !base.contains("YOUR-WORKER") && !base.contains("REPLACE_ME")

    fun request(path: String, body: JSONObject? = null, method: String = if (body == null) "GET" else "POST"): JSONObject {
        if (!isConfigured()) throw Exception("VITRAXIS backend is not configured in the build. Set vitraxisBackendUrl in gradle.properties and rebuild.")
        val c = (URL(base + path).openConnection() as HttpURLConnection).apply {
            requestMethod = method; connectTimeout = 15000; readTimeout = 120000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "VITRAXIS-Android/2.0")
            if (body != null) { doOutput = true; setRequestProperty("Content-Type", "application/json") }
        }
        if (body != null) c.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
        val code = c.responseCode
        val stream = if (code in 200..299) c.inputStream else c.errorStream
        val raw = stream?.bufferedReader()?.use { it.readText() } ?: "{}"
        val out = try { JSONObject(raw) } catch (_: Exception) { JSONObject().put("error", raw.take(500)) }
        if (code !in 200..299) throw Exception(out.optString("error", out.optString("message", "Backend request failed ($code)")))
        return out
    }

    fun health(): JSONObject = request("/health")
    fun chat(body: JSONObject): JSONObject = request("/v1/chat", body)
    fun generateImage(prompt: String, aspect: String): ByteArray {
        val out = request("/v1/image", JSONObject().put("prompt", prompt).put("aspect", aspect))
        val b64 = out.optString("imageBase64")
        if (b64.isBlank()) throw Exception(out.optString("error", "The image service returned no image."))
        return Base64.decode(b64, Base64.DEFAULT)
    }
}
