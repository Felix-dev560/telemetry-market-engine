package com.felix.telemetry

import android.content.Context
import org.json.JSONObject

/** Keeps the person's login on this phone, and their collecting switch. */
class AuthStore(context: Context) {
    private val prefs = context.getSharedPreferences("auth", Context.MODE_PRIVATE)

    fun isLoggedIn(): Boolean = prefs.getString(KEY_REFRESH, null) != null

    fun accessToken(): String? = prefs.getString(KEY_ACCESS, null)

    fun refreshToken(): String? = prefs.getString(KEY_REFRESH, null)

    fun collecting(): Boolean = prefs.getBoolean(KEY_COLLECTING, true)

    fun save(access: String, refresh: String) {
        prefs.edit().putString(KEY_ACCESS, access).putString(KEY_REFRESH, refresh).apply()
    }

    fun setCollecting(value: Boolean) {
        prefs.edit().putBoolean(KEY_COLLECTING, value).apply()
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    /**
     * Calls the server as the logged-in person. If the login has expired,
     * it renews it once and tries again. Call from a background thread only.
     */
    fun call(path: String, body: Any?): ApiResult? {
        val token = accessToken() ?: return null
        val first = Api.post(path, body, token)
        if (first.code != 401) return first

        val refresh = refreshToken() ?: return null
        val renewed = Api.post("/api/refresh", JSONObject().put("refresh_token", refresh))
        val tokens = renewed.body
        if (renewed.code != 200 || tokens == null) {
            clear()
            return first
        }
        save(tokens.getString("access_token"), tokens.getString("refresh_token"))
        return Api.post(path, body, accessToken())
    }

    private companion object {
        const val KEY_ACCESS = "access_token"
        const val KEY_REFRESH = "refresh_token"
        const val KEY_COLLECTING = "collecting"
    }
}
