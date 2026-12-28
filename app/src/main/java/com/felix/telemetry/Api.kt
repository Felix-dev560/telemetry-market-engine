package com.felix.telemetry

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

class ApiResult(val code: Int, val body: JSONObject?)

/** Talks to the server. Call from a background thread only. */
object Api {
    fun post(path: String, body: Any?, token: String? = null): ApiResult {
        val conn = URL(BuildConfig.API_BASE + path).openConnection() as HttpURLConnection
        return try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 15_000
            conn.readTimeout = 20_000
            conn.setRequestProperty("Content-Type", "application/json")
            if (token != null) conn.setRequestProperty("Authorization", "Bearer $token")
            if (body != null) {
                conn.doOutput = true
                conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            ApiResult(code, runCatching { JSONObject(text) }.getOrNull())
        } catch (e: Exception) {
            ApiResult(-1, null)
        } finally {
            conn.disconnect()
        }
    }
}
