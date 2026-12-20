package com.nova.launcher

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val screenBackground = Color.rgb(16, 16, 20)
    private val primaryText = Color.rgb(242, 240, 248)
    private val secondaryText = Color.rgb(155, 151, 168)
    private val accentColor = Color.rgb(167, 139, 250)
    private lateinit var appList: LinearLayout
    private lateinit var search: EditText
    private lateinit var clockView: TextView
    private lateinit var dateView: TextView
    private var apps: List<LaunchableApp> = emptyList()

    data class LaunchableApp(val label: String, val packageName: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = screenBackground
        window.navigationBarColor = screenBackground
        buildScreen()
        loadApps()
        renderApps("")
        updateClock()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(30), dp(24), dp(18))
            setBackgroundColor(screenBackground)
        }

        val brand = TextView(this).apply {
            text = "N O V A"
            textSize = 14f
            letterSpacing = 0.22f
            setTextColor(accentColor)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(brand)

        clockView = TextView(this).apply {
            textSize = 54f
            setTextColor(primaryText)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
        root.addView(clockView)

        dateView = TextView(this).apply {
            textSize = 14f
            setTextColor(secondaryText)
            setPadding(0, 0, 0, dp(22))
        }
        root.addView(dateView)

        search = EditText(this).apply {
            hint = "Search apps"
            setSingleLine(true)
            textSize = 16f
            setTextColor(primaryText)
            setHintTextColor(secondaryText)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            setBackground(rounded(Color.rgb(30, 30, 36), dp(14)))
            addTextChangedListener(SimpleTextWatcher { renderApps(it) })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, -2))

        val heading = TextView(this).apply {
            text = "YOUR APPS"
            textSize = 11f
            letterSpacing = 0.16f
            setTextColor(secondaryText)
            setPadding(dp(2), dp(24), 0, dp(10))
        }
        root.addView(heading)

        val scroll = ScrollView(this).apply { isFillViewport = true }
        appList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(appList)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        apps = resolved.map {
            LaunchableApp(it.loadLabel(packageManager).toString(), it.activityInfo.packageName)
        }.distinctBy { it.packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }
    }

    private fun renderApps(query: String) {
        if (!::appList.isInitialized) return
        appList.removeAllViews()
        val filtered = apps.filter { it.label.contains(query.trim(), ignoreCase = true) }
        filtered.forEach { app ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(13), dp(8), dp(13))
                isClickable = true
                isFocusable = true
                setOnClickListener { launchApp(app.packageName) }
            }
            val initial = TextView(this).apply {
                text = app.label.take(1).uppercase(Locale.getDefault())
                textSize = 15f
                typeface = Typeface.DEFAULT_BOLD
                gravity = Gravity.CENTER
                setTextColor(accentColor)
                setBackground(rounded(Color.rgb(39, 34, 53), dp(12)))
            }
            row.addView(initial, LinearLayout.LayoutParams(dp(38), dp(38)))

            val name = TextView(this).apply {
                text = app.label
                textSize = 17f
                setTextColor(primaryText)
                setPadding(dp(16), 0, 0, 0)
            }
            row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))

            val arrow = TextView(this).apply {
                text = "›"
                textSize = 25f
                setTextColor(secondaryText)
            }
            row.addView(arrow)
            appList.addView(row, LinearLayout.LayoutParams(-1, -2))
            appList.addView(View(this).apply {
                setBackgroundColor(Color.rgb(39, 38, 46))
            }, LinearLayout.LayoutParams(-1, dp(1)))
        }
        if (filtered.isEmpty()) {
            appList.addView(TextView(this).apply {
                text = "No apps found"
                setTextColor(secondaryText)
                setPadding(dp(4), dp(20), 0, dp(20))
            })
        }
    }

    private fun launchApp(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let { startActivity(it) }
    }

    private fun updateClock() {
        val now = Date()
        clockView.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        dateView.text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)
        clockView.postDelayed({ updateClock() }, 30_000)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
