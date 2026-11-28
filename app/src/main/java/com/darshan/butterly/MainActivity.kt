package com.darshan.butterly

import android.app.Activity
import android.content.Intent
import android.content.IntentFilter
import android.os.Bundle
import android.os.BatteryManager
import android.provider.Settings
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*

class MainActivity : Activity() {
    private val bg = Color.rgb(10, 15, 22)
    private val panel = Color.rgb(20, 28, 39)
    private val panel2 = Color.rgb(26, 36, 49)
    private val white = Color.rgb(238, 243, 248)
    private val muted = Color.rgb(149, 164, 181)
    private val mint = Color.rgb(70, 224, 180)
    private val amber = Color.rgb(255, 190, 90)
    private var battery = 0
    private var charging = false
    private var temp = 0.0
    private var volts = 0.0
    private var mode = 1
    private var target = 6
    private lateinit var pct: TextView
    private lateinit var bar: ProgressBar
    private lateinit var status: TextView
    private lateinit var estimate: TextView
    private lateinit var estimateNote: TextView
    private lateinit var modes: LinearLayout
    private lateinit var targetText: TextView
    private lateinit var tips: LinearLayout
    private val modeNames = arrayOf("Normal", "Saver", "Emergency")
    private val modeNotes = arrayOf("Everyday use", "Reduced drain", "Essentials only")
    private val assumedRates = doubleArrayOf(5.0, 3.0, 1.6) // illustrative %/hour, not measured

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = bg
        window.navigationBarColor = bg
        makeUi()
        refreshBattery()
    }

    private fun makeUi() {
        val scroll = ScrollView(this).apply { setBackgroundColor(bg) }
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(20), dp(16), dp(20), dp(28))
        }
        scroll.addView(page)
        setContentView(scroll)

        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val logo = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        logo.addView(txt("BUTTERLY", 19, white, true))
        logo.addView(txt("BATTERY SURVIVAL", 10, muted, true))
        header.addView(logo, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(txt("● LIVE", 11, mint, true))
        page.addView(header)
        page.addView(gap(18))

        val hero = card(panel, 20)
        val inside = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
        }
        inside.addView(txt("BATTERY REMAINING", 11, muted, true))
        inside.addView(gap(5))
        val line = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        pct = txt("--%", 48, white, true)
        line.addView(pct, LinearLayout.LayoutParams(0, -2, 1f))
        bar = ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
            max = 100
            progressTintList = android.content.res.ColorStateList.valueOf(mint)
            progressBackgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(43, 55, 70))
        }
        line.addView(bar, LinearLayout.LayoutParams(dp(110), dp(8)))
        inside.addView(line)
        status = txt("Checking battery…", 13, muted)
        inside.addView(status)
        inside.addView(gap(18))
        inside.addView(txt("ESTIMATED SURVIVAL", 10, muted, true))
        estimate = txt("—", 29, mint, true)
        inside.addView(estimate)
        estimateNote = txt("Choose a profile to estimate battery life", 12, muted)
        inside.addView(estimateNote)
        hero.addView(inside)
        page.addView(hero)
        page.addView(gap(12))

        val stats = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        stats.addView(stat("TEMP", "--"), LinearLayout.LayoutParams(0, -2, 1f))
        stats.addView(stat("VOLTAGE", "--"), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8); rightMargin = dp(8) })
        stats.addView(stat("STATUS", "--"), LinearLayout.LayoutParams(0, -2, 1f))
        page.addView(stats)
        page.addView(gap(20))

        page.addView(txt("SURVIVAL MODE", 14, white, true))
        page.addView(txt("Choose how aggressively to reduce power use", 12, muted))
        page.addView(gap(10))
        modes = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        page.addView(modes)
        renderModes()
        page.addView(gap(18))

        val targetCard = card(panel, 16)
        val targetContent = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(12), dp(16), dp(12)) }
        val targetLine = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        targetLine.addView(txt("Survival target", 14, white, true), LinearLayout.LayoutParams(0, -2, 1f))
        targetText = txt("$target hours", 15, mint, true)
        targetLine.addView(targetText)
        targetContent.addView(targetLine)
        val slider = SeekBar(this).apply {
            max = 23; progress = target - 1
            progressTintList = android.content.res.ColorStateList.valueOf(mint)
            thumbTintList = android.content.res.ColorStateList.valueOf(mint)
        }
        targetContent.addView(slider)
        slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(s: SeekBar?, value: Int, user: Boolean) {
                target = value + 1
                targetText.text = "$target hours"
                renderTips()
            }
            override fun onStartTrackingTouch(s: SeekBar?) {}
            override fun onStopTrackingTouch(s: SeekBar?) {}
        })
        targetCard.addView(targetContent)
        page.addView(targetCard)
        page.addView(gap(18))

        page.addView(txt("SURVIVAL CHECKLIST", 14, white, true))
        page.addView(txt("Actionable steps — you decide what to apply", 12, muted))
        page.addView(gap(10))
        tips = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        page.addView(tips)
        page.addView(gap(18))

        page.addView(txt("QUICK CONTROLS", 14, white, true))
        page.addView(txt("Jump directly to Android settings", 12, muted))
        page.addView(gap(10))
        val controls = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        controls.addView(action("Battery Saver", "System battery saver settings", mint) { open(Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)) })
        controls.addView(gap(8))
        controls.addView(action("Battery usage", "Review app drain and restrict apps", white) { open(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)) })
        controls.addView(gap(8))
        controls.addView(action("Display", "Lower brightness and screen timeout", white) { open(Intent(Settings.ACTION_DISPLAY_SETTINGS)) })
        controls.addView(gap(8))
        controls.addView(action("Location", "Disable when not needed", white) { open(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) })
        controls.addView(gap(8))
        controls.addView(action("Bluetooth", "Disconnect accessories if unused", white) { open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) })
        page.addView(controls)
        page.addView(gap(18))
        page.addView(txt("Runtime estimates are illustrative, not live power measurements. Actual drain depends on signal, display, apps, radio use and battery health. Android does not allow ordinary apps to silently force-stop other apps.", 11, muted))
        page.addView(gap(12))
        page.addView(action("Refresh reading", "Update battery information now", mint) { refreshBattery() })
    }

    private fun renderModes() {
        modes.removeAllViews()
        modeNames.forEachIndexed { index, name ->
            val active = index == mode
            val chip = TextView(this).apply {
                text = name + "\n" + modeNotes[index]
                textSize = 12f
                gravity = Gravity.CENTER
                setTextColor(if (active) bg else white)
                setPadding(dp(7), dp(10), dp(7), dp(10))
                background = rounded(if (active) mint else panel2, 12)
                setOnClickListener { mode = index; renderModes(); renderTips() }
            }
            modes.addView(chip, LinearLayout.LayoutParams(0, dp(64), 1f).apply { if (index > 0) leftMargin = dp(7) })
        }
    }

    private fun refreshBattery() {
        val data = registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        battery = data?.let {
            val l = it.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val s = it.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (l >= 0 && s > 0) l * 100 / s else 0
        } ?: 0
        val st = data?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        charging = st == BatteryManager.BATTERY_STATUS_CHARGING || st == BatteryManager.BATTERY_STATUS_FULL
        temp = (data?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
        volts = (data?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000.0
        pct.text = "$battery%"
        bar.progress = battery
        status.text = if (charging) "Charging / connected to power" else "On battery • pick a survival profile"
        updateStat(0, if (temp > 0) "%.1f°".format(temp) else "N/A")
        updateStat(1, if (volts > 0) "%.2f V".format(volts) else "N/A")
        updateStat(2, if (charging) "Charging" else "Discharging")
        renderTips()
    }

    private fun updateStat(index: Int, value: String) {
        val root = (window.decorView.findViewById<View>(android.R.id.content) as? ScrollView)?.getChildAt(0) as? LinearLayout ?: return
        val row = root.getChildAt(4) as? LinearLayout ?: return
        val box = row.getChildAt(index) as? LinearLayout ?: return
        (box.getChildAt(2) as? TextView)?.text = value
    }

    private fun renderTips() {
        if (!::tips.isInitialized) return
        tips.removeAllViews()
        val rate = assumedRates[mode]
        val hrs = if (rate > 0) battery / rate else 0.0
        estimate.text = if (charging) "Charging" else duration(hrs)
        estimateNote.text = if (charging) "Unplug to estimate remaining runtime" else "Rough estimate • assumed " + "%.1f".format(rate) + "% drain/hour"
        val allowed = battery.toDouble() / target
        val ok = allowed >= rate
        val banner = card(if (ok) Color.rgb(17, 55, 48) else Color.rgb(58, 38, 28), 14)
        banner.orientation = LinearLayout.VERTICAL
        banner.setPadding(dp(14), dp(12), dp(14), dp(12))
        banner.addView(txt(if (ok) "TARGET LOOKS ACHIEVABLE" else "TARGET NEEDS STRICTER SAVING", 12, if (ok) mint else amber, true))
        banner.addView(gap(4))
        banner.addView(txt("To last $target hours, average drain must stay below " + "%.1f".format(allowed) + "% per hour", 13, white))
        tips.addView(banner)
        tips.addView(gap(8))
        val list = when {
            battery <= 10 -> listOf("Enable Battery Saver now", "Reduce brightness to minimum comfortable level", "Keep screen off; avoid video, camera and navigation", "Turn off hotspot and unused radios", "Reserve charge for essential calls/messages")
            mode == 2 -> listOf("Enable Battery Saver or extreme power saving", "Use Airplane mode; re-enable only essential connectivity", "Keep display off; limit use to essentials", "Disable hotspot, location and Bluetooth if unused", "Avoid video, camera, games and large downloads")
            mode == 1 -> listOf("Turn on Battery Saver", "Lower brightness and shorten screen timeout", "Turn off hotspot and location when not needed", "Disable Bluetooth when accessories aren't in use", "Review battery usage and restrict rarely used apps")
            else -> listOf("Reduce brightness and screen timeout", "Avoid high-drain video, games and camera", "Turn off hotspot / location when not needed", "Prefer stable Wi-Fi if mobile signal is weak", "Review Android battery usage for high-drain apps")
        }
        list.forEachIndexed { i, item -> tips.addView(tip(i + 1, item)); tips.addView(gap(7)) }
        tips.addView(txt("Drain rates are assumptions, not app-by-app measurements. Use Android Battery usage for actual consumption data.", 11, muted))
    }

    private fun duration(hours: Double): String {
        val mins = (hours * 60).toInt().coerceAtLeast(0)
        return if (mins >= 60) (mins / 60).toString() + "h " + (mins % 60) + "m" else "$mins min"
    }

    private fun stat(title: String, value: String) = card(panel, 12).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(10), dp(12), dp(10), dp(12))
        addView(txt(title, 9, muted, true))
        addView(gap(4))
        addView(txt(value, 13, white, true))
    }

    private fun tip(n: Int, message: String) = card(panel, 12).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(13), dp(12), dp(13), dp(12))
        val badge = TextView(this@MainActivity).apply {
            text = n.toString(); textSize = 12f; setTextColor(mint); gravity = Gravity.CENTER
            background = rounded(panel2, 24)
        }
        addView(badge, LinearLayout.LayoutParams(dp(28), dp(28)))
        addView(txt(message, 13, white), LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(12) })
    }

    private fun action(title: String, sub: String, accent: Int, callback: () -> Unit) = card(panel2, 14).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(14), dp(12), dp(14), dp(12))
        addView(txt("›", 24, accent, true), LinearLayout.LayoutParams(dp(24), -2))
        val stack = LinearLayout(this@MainActivity).apply { orientation = LinearLayout.VERTICAL }
        stack.addView(txt(title, 14, white, true))
        stack.addView(txt(sub, 11, muted))
        addView(stack, LinearLayout.LayoutParams(0, -2, 1f).apply { leftMargin = dp(8) })
        setOnClickListener { callback() }
    }

    private fun open(intent: Intent) { try { startActivity(intent) } catch (_: Exception) { Toast.makeText(this, "Setting not available on this device", Toast.LENGTH_SHORT).show() } }
    private fun txt(s: String, size: Int, color: Int, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size.toFloat(); setTextColor(color); if (bold) setTypeface(typeface, Typeface.BOLD)
    }
    private fun gap(h: Int) = View(this).apply { layoutParams = LinearLayout.LayoutParams(1, dp(h)) }
    private fun card(color: Int, radius: Int) = LinearLayout(this).apply { background = rounded(color, radius); layoutParams = LinearLayout.LayoutParams(-1, -2) }
    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(radius).toFloat() }
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
}
