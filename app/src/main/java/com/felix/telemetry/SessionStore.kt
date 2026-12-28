package com.felix.telemetry

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Session(
    val id: String,
    val category: String,
    val state: String,
    val area: String,
    val startedAt: Long,
    val endsAt: Long,   // the session stops by itself at this time
    val endedAt: Long?, // null while the session is running
    val locationCheck: String = "unchecked", // "ok", "mock" or "unchecked"
    val synced: Boolean = false
)

/** Keeps the sessions the person records on this phone until they are sent. */
class SessionStore(context: Context) {
    private val prefs = context.getSharedPreferences("sessions", Context.MODE_PRIVATE)

    fun all(): List<Session> {
        val arr = JSONArray(prefs.getString(KEY, "[]"))
        return (0 until arr.length()).map { fromJson(arr.getJSONObject(it)) }
    }

    /** The running session, or null. Closes any session whose time has passed. */
    fun running(now: Long = System.currentTimeMillis()): Session? {
        closeExpired(now)
        return all().firstOrNull { it.endedAt == null }
    }

    fun start(category: String, state: String, area: String, locationCheck: String, now: Long = System.currentTimeMillis()) {
        require(running(now) == null) { "A session is already running" }
        val session = Session(
            id = UUID.randomUUID().toString(),
            category = category,
            state = state,
            area = area,
            startedAt = now,
            endsAt = now + SESSION_MS,
            endedAt = null,
            locationCheck = locationCheck
        )
        save(all() + session)
    }

    fun stop(now: Long = System.currentTimeMillis()) {
        save(all().map { if (it.endedAt == null) it.copy(endedAt = minOf(now, it.endsAt)) else it })
    }

    fun delete(id: String) {
        save(all().filter { it.id != id })
    }

    /** Finished sessions that have not been sent yet. */
    fun unsynced(): List<Session> = all().filter { it.endedAt != null && !it.synced }

    fun markSynced(ids: Set<String>) {
        save(all().map { if (it.id in ids) it.copy(synced = true) else it })
    }

    fun exportArray(): JSONArray {
        val arr = JSONArray()
        all().forEach { arr.put(toJson(it)) }
        return arr
    }

    fun clear() {
        prefs.edit().clear().apply()
    }

    private fun closeExpired(now: Long) {
        val list = all()
        val updated = list.map {
            if (it.endedAt == null && now >= it.endsAt) it.copy(endedAt = it.endsAt) else it
        }
        if (updated != list) save(updated)
    }

    private fun save(list: List<Session>) {
        val arr = JSONArray()
        list.forEach { arr.put(persistJson(it)) }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    /** The shape the server expects when sending or exporting a session. */
    fun toJson(s: Session): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("category", s.category)
        put("state", s.state)
        put("area", s.area)
        put("startedAt", s.startedAt)
        put("endsAt", s.endsAt)
        put("endedAt", s.endedAt ?: JSONObject.NULL)
        put("locationCheck", s.locationCheck)
    }

    private fun persistJson(s: Session): JSONObject = toJson(s).apply {
        put("synced", s.synced)
    }

    private fun fromJson(o: JSONObject) = Session(
        id = o.getString("id"),
        category = o.getString("category"),
        state = o.getString("state"),
        area = o.getString("area"),
        startedAt = o.getLong("startedAt"),
        endsAt = o.getLong("endsAt"),
        endedAt = if (o.isNull("endedAt")) null else o.getLong("endedAt"),
        locationCheck = o.optString("locationCheck", "unchecked"),
        synced = o.optBoolean("synced", false)
    )

    companion object {
        private const val KEY = "list"
        const val SESSION_MS = 30L * 60L * 1000L
        val CATEGORIES = listOf(
            "Phones & electronics",
            "Groceries",
            "Food delivery",
            "Fashion",
            "Home & furniture",
            "Solar & energy",
            "Vehicles",
            "Travel"
        )
    }
}
