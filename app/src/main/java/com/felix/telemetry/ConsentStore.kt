package com.felix.telemetry

import android.content.Context

/** Remembers that the person has read the privacy notice and agreed. */
class ConsentStore(context: Context) {
    private val prefs = context.getSharedPreferences("consent", Context.MODE_PRIVATE)

    fun isAccepted(): Boolean = prefs.getBoolean(KEY_ACCEPTED, false)

    fun accept() {
        prefs.edit().putBoolean(KEY_ACCEPTED, true).apply()
    }

    fun withdraw() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_ACCEPTED = "accepted"
    }
}
