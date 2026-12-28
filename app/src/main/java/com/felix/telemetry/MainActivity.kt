package com.felix.telemetry

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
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
import com.google.android.material.switchmaterial.SwitchMaterial
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : AppCompatActivity() {
    private lateinit var consent: ConsentStore
    private lateinit var sessions: SessionStore
    private lateinit var auth: AuthStore
    private var onHome = false
    private var pendingStart: Triple<String, String, String>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consent = ConsentStore(this)
        sessions = SessionStore(this)
        auth = AuthStore(this)
        when {
            auth.isLoggedIn() -> showHome()
            consent.isAccepted() -> showAuth()
            else -> showConsent()
        }
    }

    override fun onResume() {
        super.onResume()
        // Re-check the timer, so a session that ran out while the app was closed is closed.
        if (onHome) renderHome()
    }

    /** Runs slow work (network, disk) off the screen thread, then updates the screen. */
    private fun <T> background(work: () -> T, done: (T) -> Unit) {
        Thread {
            val result = work()
            runOnUiThread { done(result) }
        }.start()
    }

    private fun errorText(result: ApiResult?): String =
        result?.body?.optString("error").takeUnless { it.isNullOrEmpty() }
            ?: getString(R.string.network_error)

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
            showAuth()
        }
        decline.setOnClickListener { finish() }
    }

    private fun showAuth() {
        onHome = false
        setContentView(R.layout.activity_auth)
        val email = findViewById<EditText>(R.id.emailInput)
        val password = findViewById<EditText>(R.id.passwordInput)

        fun credentials(): JSONObject = JSONObject()
            .put("email", email.text.toString().trim())
            .put("password", password.text.toString())

        findViewById<Button>(R.id.loginButton).setOnClickListener {
            val body = credentials()
            background({ Api.post("/api/login", body) }) { finishLogin(it) }
        }
        findViewById<Button>(R.id.createButton).setOnClickListener {
            val body = credentials()
            background({
                val signup = Api.post("/api/signup", body)
                if (signup.code == 201) Api.post("/api/login", body) else signup
            }) { finishLogin(it) }
        }
    }

    private fun finishLogin(result: ApiResult) {
        val tokens = result.body
        if (result.code == 200 && tokens != null) {
            auth.save(tokens.getString("access_token"), tokens.getString("refresh_token"))
            Sync.schedule(this)
            showHome()
        } else {
            Toast.makeText(this, errorText(result), Toast.LENGTH_LONG).show()
        }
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
        findViewById<Button>(R.id.settingsButton).setOnClickListener { showSettings() }
        renderHome()
        background({ Sync.run(applicationContext) }) { }
    }

    private fun showSettings() {
        onHome = false
        setContentView(R.layout.activity_settings)

        val collect = findViewById<SwitchMaterial>(R.id.collectSwitch)
        collect.isChecked = auth.collecting()
        collect.setOnCheckedChangeListener { _, checked ->
            auth.setCollecting(checked)
            val body = JSONObject().put("collecting", checked)
            background({ auth.call("/api/settings", body) }) { result ->
                if (result == null || result.code != 200) {
                    Toast.makeText(this, errorText(result), Toast.LENGTH_LONG).show()
                }
            }
        }

        findViewById<Button>(R.id.backButton).setOnClickListener { showHome() }
        findViewById<Button>(R.id.logoutButton).setOnClickListener {
            auth.clear()
            sessions.clear()
            showAuth()
        }
        findViewById<Button>(R.id.deleteButton).setOnClickListener {
            AlertDialog.Builder(this)
                .setMessage(R.string.delete_account_confirm)
                .setPositiveButton(R.string.delete_account_label) { _, _ ->
                    background({ auth.call("/api/delete-account", null) }) { result ->
                        if (result?.code == 200) {
                            auth.clear()
                            sessions.clear()
                            consent.withdraw()
                            showConsent()
                        } else {
                            Toast.makeText(this, errorText(result), Toast.LENGTH_LONG).show()
                        }
                    }
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
        }
    }

    private fun toggleSession() {
        if (sessions.running() != null) {
            sessions.stop()
            background({ Sync.run(applicationContext) }) { }
            renderHome()
            return
        }

        val state = findViewById<EditText>(R.id.stateInput).text.toString().trim()
        val area = findViewById<EditText>(R.id.areaInput).text.toString().trim()
        if (state.isEmpty() || area.isEmpty()) {
            Toast.makeText(this, R.string.need_area, Toast.LENGTH_SHORT).show()
            return
        }
        val category = findViewById<Spinner>(R.id.categorySpinner).selectedItem as String
        pendingStart = Triple(category, state, area)

        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            startPending(withLocation = true)
        } else {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION), REQ_LOCATION)
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_LOCATION) {
            val granted = grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED
            startPending(withLocation = granted)
        }
    }

    private fun startPending(withLocation: Boolean) {
        val p = pendingStart ?: return
        pendingStart = null
        val check = if (withLocation) locationCheck() else "unchecked"
        sessions.start(p.first, p.second, p.third, check)
        renderHome()
    }

    /** Checks once whether the phone is reporting a fake (mock) location. Coordinates are never stored. */
    @SuppressLint("MissingPermission")
    private fun locationCheck(): String {
        val lm = getSystemService(LOCATION_SERVICE) as LocationManager
        val fix = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
            .mapNotNull { runCatching { lm.getLastKnownLocation(it) }.getOrNull() }
            .maxByOrNull { it.time }
            ?: return "unchecked"
        @Suppress("DEPRECATION")
        val mock = if (Build.VERSION.SDK_INT >= 31) fix.isMock else fix.isFromMockProvider
        return if (mock) "mock" else "ok"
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

        val whenFormat = SimpleDateFormat("d MMM, h:mm a", Locale.ENGLISH)
        finished.forEach { s ->
            val minutes = ((s.endedAt ?: s.startedAt) - s.startedAt) / 60000
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(12), 0, dp(12))
            }
            row.addView(TextView(this).apply {
                text = "${s.category}\n${s.state}, ${s.area}\n${whenFormat.format(Date(s.startedAt))} · $minutes min"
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
        val json = JSONObject()
            .put("exported_at", System.currentTimeMillis())
            .put("sessions", sessions.exportArray())
        val share = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.export_subject))
            putExtra(Intent.EXTRA_TEXT, json.toString(2))
        }
        startActivity(Intent.createChooser(share, null))
    }

    private fun dp(value: Int): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value.toFloat(), resources.displayMetrics).toInt()

    companion object {
        private const val REQ_LOCATION = 1
    }
}
