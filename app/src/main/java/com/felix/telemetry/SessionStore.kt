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
    val endedAt: Long?  // null while the session is running
)

/** Keeps the sessions the person chooses to record. Everything stays on this phone for now. */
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

    fun start(category: String, state: String, area: String, now: Long = System.currentTimeMillis()) {
        require(running(now) == null) { "A session is already running" }
        val session = Session(
            id = UUID.randomUUID().toString(),
            category = category,
            state = state,
            area = area,
            startedAt = now,
            endsAt = now + SESSION_MS,
            endedAt = null
        )
        save(all() + session)
    }

    fun stop(now: Long = System.currentTimeMillis()) {
        save(all().map { if (it.endedAt == null) it.copy(endedAt = minOf(now, it.endsAt)) else it })
    }

    fun delete(id: String) {
        save(all().filter { it.id != id })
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
        list.forEach { arr.put(toJson(it)) }
        prefs.edit().putString(KEY, arr.toString()).apply()
    }

    private fun toJson(s: Session): JSONObject = JSONObject().apply {
        put("id", s.id)
        put("category", s.category)
        put("state", s.state)
        put("area", s.area)
        put("startedAt", s.startedAt)
        put("endsAt", s.endsAt)
        put("endedAt", s.endedAt ?: JSONObject.NULL)
    }

    private fun fromJson(o: JSONObject) = Session(
        id = o.getString("id"),
        category = o.getString("category"),
        state = o.getString("state"),
        area = o.getString("area"),
        startedAt = o.getLong("startedAt"),
        endsAt = o.getLong("endsAt"),
        endedAt = if (o.isNull("endedAt")) null else o.getLong("endedAt")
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
