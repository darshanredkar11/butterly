package com.darshan.butterly

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.provider.Settings
import android.graphics.Color
import android.widget.*

class MainActivity : Activity() {
    private lateinit var levelText: TextView
    private lateinit var details: TextView
    private lateinit var advice: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 36, 28, 28)
            setBackgroundColor(Color.rgb(12, 17, 25))
        }
        root.addView(TextView(this).apply {
            text = "BUTTERLY"
            textSize = 24f
            setTextColor(Color.WHITE)
        })
        root.addView(TextView(this).apply {
            text = "Battery survival companion"
            textSize = 14f
            setTextColor(Color.LTGRAY)
        })
        levelText = TextView(this).apply {
            textSize = 44f
            setTextColor(Color.WHITE)
            setPadding(0, 28, 0, 8)
        }
        details = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.LTGRAY)
            setPadding(0, 0, 0, 20)
        }
        advice = TextView(this).apply {
            textSize = 16f
            setTextColor(Color.WHITE)
        }
        root.addView(levelText)
        root.addView(details)
        root.addView(TextView(this).apply {
            text = "SURVIVAL PLAN"
            setTextColor(Color.rgb(92, 220, 175))
            textSize = 14f
            setPadding(0, 12, 0, 10)
        })
        root.addView(advice)
        root.addView(Button(this).apply {
            text = "Refresh"
            setOnClickListener { updateBattery() }
        })
        root.addView(Button(this).apply {
            text = "Battery settings"
            setOnClickListener { startActivity(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) }
        })
        setContentView(root)
        updateBattery()
    }

    private fun updateBattery() {
        val batteryIntent = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val plugged = status == BatteryManager.BATTERY_STATUS_CHARGING || status == BatteryManager.BATTERY_STATUS_FULL
        val temperature = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        val voltage = (batteryIntent?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000.0
        levelText.text = "$pct%"
        details.text = "Temperature: ${if (temperature > 0) "%.1f°C".format(temperature) else "N/A"} | Voltage: ${if (voltage > 0) "%.2f V".format(voltage) else "N/A"}\n${if (plugged) "Charging" else "On battery"}"
        advice.text = adviceFor(pct, plugged)
    }

    private fun adviceFor(pct: Int, plugged: Boolean): String {
        if (plugged) return "Charging. Survival recommendations are optional."
        val lines = mutableListOf<String>()
        if (pct <= 15) lines += "• Critical: enable Battery Saver now."
        else if (pct <= 35) lines += "• Low battery: enable Battery Saver and lower brightness."
        else lines += "• Enable Battery Saver if you need the phone to last."
        lines += listOf(
            "• Lower brightness and screen timeout.",
            "• Turn off hotspot, GPS and Bluetooth when unused.",
            "• Prefer Wi‑Fi when mobile signal is weak.",
            "• Restrict background apps via Android settings.",
            "• Avoid camera, gaming and video-heavy use."
        )
        return lines.joinToString("\n")
    }
}
