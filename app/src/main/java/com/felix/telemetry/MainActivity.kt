package com.felix.telemetry

import android.app.AlertDialog
import android.content.Intent
import android.os.Bundle
import android.util.TypedValue
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var consent: ConsentStore
    private lateinit var sessions: SessionStore
    private var onHome = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consent = ConsentStore(this)
        sessions = SessionStore(this)
        if (consent.isAccepted()) showHome() else showConsent()
    }

    override fun onResume() {
        super.onResume()
        // Re-check the timer, so a session that ran out while the app was closed is closed.
        if (onHome) renderHome()
    }

    private fun showConsent() {
        onHome = false
        setContentView(R.layout.activity_consent)
        val agree = findViewById<CheckBox>(R.id.agreeBox)
        val start = findViewById<Button>(R.id.startButton)
        val decline = findViewById<Button>(R.id.declineButton)

        start.isEnabled = false
        agree.setOnCheckedChangeListener { _, checked -> start.isEnabled = checked }
        start.setOnClickListener {
            consent.accept()
            showHome()
        }
        decline.setOnClickListener { finish() }
    }

    private fun showHome() {
        setContentView(R.layout.activity_home)
        onHome = true

        findViewById<Spinner>(R.id.categorySpinner).adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            SessionStore.CATEGORIES
        )
        findViewById<Button>(R.id.sessionButton).setOnClickListener { toggleSession() }
        findViewById<Button>(R.id.exportButton).setOnClickListener { exportData() }
        findViewById<Button>(R.id.withdrawButton).setOnClickListener {
            consent.withdraw()
            sessions.clear()
            showConsent()
        }
        renderHome()
    }

    private fun toggleSession() {
        if (sessions.running() != null) {
            sessions.stop()
        } else {
            val state = findViewById<EditText>(R.id.stateInput).text.toString().trim()
            val area = findViewById<EditText>(R.id.areaInput).text.toString().trim()
            if (state.isEmpty() || area.isEmpty()) {
                Toast.makeText(this, R.string.need_area, Toast.LENGTH_SHORT).show()
                return
            }
            val category = findViewById<Spinner>(R.id.categorySpinner).selectedItem as String
            sessions.start(category, state, area)
        }
        renderHome()
    }

    private fun renderHome() {
        val running = sessions.running()
        val done = sessions.all().count { it.endedAt != null }
        val time = SimpleDateFormat("h:mm a", Locale.ENGLISH)

        findViewById<TextView>(R.id.statusText).text = if (running != null) {
            getString(R.string.status_running, time.format(Date(running.startedAt)), time.format(Date(running.endsAt)))
        } else {
            getString(R.string.status_idle, done)
        }
        findViewById<Button>(R.id.sessionButton).setText(
            if (running != null) R.string.stop_label else R.string.start_session_label
        )

        val idle = running == null
        findViewById<Spinner>(R.id.categorySpinner).isEnabled = idle
        findViewById<EditText>(R.id.stateInput).isEnabled = idle
        findViewById<EditText>(R.id.areaInput).isEnabled = idle

        renderHistory()
    }

    private fun renderHistory() {
        val list = findViewById<LinearLayout>(R.id.historyList)
        list.removeAllViews()
        val finished = sessions.all().filter { it.endedAt != null }.sortedByDescending { it.startedAt }
        if (finished.isEmpty()) {
            list.addView(TextView(this).apply {
                text = getString(R.string.no_sessions)
                setTextColor(getColor(R.color.muted))
                setPadding(0, dp(8), 0, dp(8))
            })
            return
        }

        val when_ = SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH)
        finished.forEach { s ->
            val minutes = ((s.endedAt ?: s.startedAt) - s.startedAt) / 60000
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(12), 0, dp(12))
            }
            row.addView(TextView(this).apply {
                text = "${s.category}\n${s.state}, ${s.area}\n${when_.format(Date(s.startedAt))} · $minutes min"
                setTextColor(getColor(R.color.ink))
                textSize = 14f
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            })
            row.addView(TextView(this).apply {
                text = getString(R.string.delete_label)
                setTextColor(getColor(R.color.primary))
                textSize = 14f
                setPadding(dp(12), dp(8), 0, dp(8))
                setOnClickListener {
                    AlertDialog.Builder(this@MainActivity)
                        .setMessage(R.string.delete_confirm)
                        .setPositiveButton(R.string.delete_label) { _, _ ->
                            sessions.delete(s.id)
                            renderHome()
                        }
                        .setNegativeButton(android.R.string.cancel, null)
                        .show()
                }
            })
            list.addView(row)
        }
    }

    private fun exportData() {
        val json = JSONObject().apply {
            put("participant_id", consent.participantId())
            put("exported_at", System.currentTimeMillis())
            put("sessions", sessions.exportArray())
        }
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.export_subject))
            putExtra(Intent.EXTRA_TEXT, json.toString(2))
        }
        startActivity(Intent.createChooser(share, null))
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()
}
