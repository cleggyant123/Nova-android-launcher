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
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val background = Color.rgb(16, 16, 20)
    private val foreground = Color.rgb(242, 240, 248)
    private val muted = Color.rgb(155, 151, 168)
    private val accent = Color.rgb(167, 139, 250)
    private lateinit var appList: LinearLayout
    private lateinit var search: EditText
    private var apps: List<LaunchableApp> = emptyList()

    data class LaunchableApp(val label: String, val packageName: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        window.decorView.systemUiVisibility = 0
        buildScreen()
        loadApps()
        renderApps("")
        updateDate()
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(30), dp(24), dp(18))
            setBackgroundColor(background)
        }

        val brand = TextView(this).apply {
            text = "N O V A"
            textSize = 14f
            letterSpacing = 0.22f
            setTextColor(accent)
            typeface = Typeface.DEFAULT_BOLD
        }
        root.addView(brand)

        val clock = TextView(this).apply {
            text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            textSize = 54f
            setTextColor(foreground)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            tag = "clock"
        }
        root.addView(clock)

        val date = TextView(this).apply {
            textSize = 14f
            setTextColor(muted)
            tag = "date"
            setPadding(0, 0, 0, dp(22))
        }
        root.addView(date)

        search = EditText(this).apply {
            hint = "Search apps"
            setSingleLine(true)
            textSize = 16f
            setTextColor(foreground)
            setHintTextColor(muted)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            background = rounded(Color.rgb( thirty(), thirty(), 36), dp(14))
            addTextChangedListener(SimpleTextWatcher { renderApps(it) })
        }
        root.addView(search, LinearLayout.LayoutParams(-1, -2))

        val heading = TextView(this).apply {
            text = "YOUR APPS"
            textSize = 11f
            letterSpacing = 0.16f
            setTextColor(muted)
            setPadding(dp(2), dp(24), 0, dp(10))
        }
        root.addView(heading)

        val scroll = ScrollView(this).apply { isFillViewport = true }
        appList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(appList)
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        setContentView(root)
    }

    private fun thirty() = 30

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        apps = resolved.map {
            LaunchableApp(
                it.loadLabel(packageManager).toString(),
                it.activityInfo.packageName
            )
        }.distinctBy { it.packageName }.sortedBy { it.label.lowercase(Locale.getDefault()) }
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
                setTextColor(accent)
                background = rounded(Color.rgb(39, 34, 53), dp(12))
            }
            row.addView(initial, LinearLayout.LayoutParams(dp(38), dp(38)))
            val name = TextView(this).apply {
                text = app.label
                textSize = 17f
                setTextColor(foreground)
                setPadding(dp(16), 0, 0, 0)
            }
            row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
            val arrow = TextView(this).apply {
                text = "›"
                textSize = 25f
                setTextColor(muted)
            }
            row.addView(arrow)
            appList.addView(row, LinearLayout.LayoutParams(-1, -2))
            val divider = View(this).apply { setBackgroundColor(Color.rgb(39, 38, 46)) }
            appList.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))
        }
        if (filtered.isEmpty()) {
            appList.addView(TextView(this).apply {
                text = "No apps found"
                setTextColor(muted)
                setPadding(dp(4), dp(20), 0, dp(20))
            })
        }
    }

    private fun launchApp(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let { startActivity(it) }
    }

    private fun updateDate() {
        findViewById<View>(android.R.id.content).post {
            val date = findViewWithTag<TextView>("date")
            val clock = findViewWithTag<TextView>("clock")
            date?.text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
            clock?.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            date?.postDelayed({ updateDate() }, 30_000)
        }
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private inline fun <reified T : View> View.findViewWithTag(tagValue: String): T? {
        if (tag == tagValue && this is T) return this
        if (this is ViewGroup) {
            for (i in 0 until childCount) {
                val found = getChildAt(i).findViewWithTag<T>(tagValue)
                if (found != null) return found
            }
        }
        return null
    }
}
