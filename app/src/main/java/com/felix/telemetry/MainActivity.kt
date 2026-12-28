package com.felix.telemetry

import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var consent: ConsentStore

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consent = ConsentStore(this)
        if (consent.isAccepted()) showHome() else showConsent()
    }

    private fun showConsent() {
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
        findViewById<Button>(R.id.withdrawButton).setOnClickListener {
            consent.withdraw()
            showConsent()
        }
    }
}
