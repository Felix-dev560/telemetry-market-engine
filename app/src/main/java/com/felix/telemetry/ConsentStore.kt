package com.felix.telemetry

import android.content.Context

/** Remembers whether the person has agreed to take part. */
class ConsentStore(context: Context) {
    private val prefs = context.getSharedPreferences("consent", Context.MODE_PRIVATE)

    fun isAccepted(): Boolean = prefs.getBoolean(KEY_ACCEPTED, false)

    fun accept() {
        prefs.edit()
            .putBoolean(KEY_ACCEPTED, true)
            .putLong(KEY_ACCEPTED_AT, System.currentTimeMillis())
            .apply()
    }

    /** Clears local consent. Server-side deletion is added in a later version. */
    fun withdraw() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_ACCEPTED = "accepted"
        const val KEY_ACCEPTED_AT = "accepted_at"
    }
}
