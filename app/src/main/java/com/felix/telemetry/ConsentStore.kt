package com.felix.telemetry

import android.content.Context
import java.util.UUID

/** Remembers whether the person has agreed to take part, and their random participant ID. */
class ConsentStore(context: Context) {
    private val prefs = context.getSharedPreferences("consent", Context.MODE_PRIVATE)

    fun isAccepted(): Boolean = prefs.getBoolean(KEY_ACCEPTED, false)

    fun participantId(): String? = prefs.getString(KEY_PARTICIPANT, null)

    fun accept() {
        prefs.edit()
            .putBoolean(KEY_ACCEPTED, true)
            .putLong(KEY_ACCEPTED_AT, System.currentTimeMillis())
            .putString(KEY_PARTICIPANT, UUID.randomUUID().toString())
            .apply()
    }

    /** Clears local consent and the participant ID. Server-side deletion is added in a later version. */
    fun withdraw() {
        prefs.edit().clear().apply()
    }

    private companion object {
        const val KEY_ACCEPTED = "accepted"
        const val KEY_ACCEPTED_AT = "accepted_at"
        const val KEY_PARTICIPANT = "participant_id"
    }
}
