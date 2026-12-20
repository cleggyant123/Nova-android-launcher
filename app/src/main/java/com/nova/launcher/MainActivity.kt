package com.nova.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.LayerDrawable
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val screenBackground = Color.rgb(30, 31, 34)
    private val primaryText = Color.rgb(250, 249, 247)
    private val secondaryText = Color.rgb(218, 217, 216)
    private var accentColor = Color.rgb(167, 139, 250)
    private val accentOptions = linkedMapOf(
        "Violet" to Color.rgb(167, 139, 250),
        "Blue" to Color.rgb(96, 165, 250),
        "Green" to Color.rgb(74, 222, 128),
        "Rose" to Color.rgb(251, 113, 133),
        "Amber" to Color.rgb(251, 191, 36)
    )
    private val prefs by lazy { getSharedPreferences("nova_settings", MODE_PRIVATE) }
    private lateinit var appList: LinearLayout
    private lateinit var search: EditText
    private lateinit var clockView: TextView
    private lateinit var dateView: TextView
    private var apps: List<LaunchableApp> = emptyList()
    private var favoritePackages = linkedSetOf<String>()
    private var hiddenPackages = linkedSetOf<String>()

    data class LaunchableApp(val label: String, val packageName: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        accentColor = accentOptions[prefs.getString("accent", "Violet")] ?: accentOptions.getValue("Violet")
        favoritePackages = prefs.getStringSet("favorites", emptySet())?.toMutableSet()?.toCollection(LinkedHashSet()) ?: linkedSetOf()
        hiddenPackages = prefs.getStringSet("hidden", emptySet())?.toMutableSet()?.toCollection(LinkedHashSet()) ?: linkedSetOf()
        window.statusBarColor = Color.rgb(65, 66, 69)
        window.navigationBarColor = Color.rgb(15, 15, 17)
        buildScreen()
        loadApps()
        addDefaultFavoritesIfNeeded()
        renderApps("")
        updateClock()
    }

    override fun onResume() {
        super.onResume()
        if (::appList.isInitialized) {
            loadApps()
            renderApps(search.text?.toString().orEmpty())
        }
    }

    private fun buildScreen() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(28), dp(22), dp(12))
            background = LayerDrawable(arrayOf(
                BitmapDrawable(resources, BitmapFactory.decodeResource(resources, R.drawable.nova_wallpaper)),
                FamilyStarsDrawable()
            ))
        }

        val topLine = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val clockColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
        }
        clockView = TextView(this).apply {
            textSize = 43f
            setTextColor(Color.WHITE)
            gravity = Gravity.START
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            setShadowLayer(dp(8).toFloat(), 0f, dp(2).toFloat(), 0x66000000)
        }
        dateView = TextView(this).apply {
            textSize = 11f
            setTextColor(Color.rgb(235, 234, 233))
            gravity = Gravity.START
            letterSpacing = 0.04f
        }
        clockColumn.addView(clockView)
        clockColumn.addView(dateView)
        topLine.addView(clockColumn, LinearLayout.LayoutParams(0, -2, 1f))

        val settings = TextView(this).apply {
            text = "⚙"
            textSize = 20f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            contentDescription = "NOVA settings"
            setPadding(dp(10), 0, dp(10), 0)
            setOnClickListener { showSettings() }
        }
        topLine.addView(settings)

        val brand = TextView(this).apply {
            text = "N O V A"
            textSize = 13f
            letterSpacing = 0.24f
            setTextColor(Color.WHITE)
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            typeface = Typeface.DEFAULT_BOLD
        }
        topLine.addView(brand)
        root.addView(topLine)

        val spacer = View(this)
        root.addView(spacer, LinearLayout.LayoutParams(1, dp(44)))

        search = EditText(this).apply {
            hint = "Search"
            setSingleLine(true)
            textSize = 15f
            setTextColor(primaryText)
            setHintTextColor(Color.rgb(210, 209, 207))
            setPadding(dp(15), dp(10), dp(15), dp(10))
            setBackground(rounded(0x55303033, dp(18)))
            addTextChangedListener(SimpleTextWatcher { renderApps(it) })
        }
        val searchParams = LinearLayout.LayoutParams(-1, -2)
        searchParams.bottomMargin = dp(9)
        root.addView(search, searchParams)

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            isVerticalScrollBarEnabled = false
            clipToPadding = false
        }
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

    private fun addDefaultFavoritesIfNeeded() {
        if (prefs.contains("favorites")) return
        val defaults = listOf("chatgpt", "whatsapp", "spotify", "camera")
        defaults.forEach { keyword ->
            apps.firstOrNull { it.label.contains(keyword, true) || it.packageName.contains(keyword, true) }
                ?.let { favoritePackages.add(it.packageName) }
        }
        saveFavorites()
    }

    private fun renderApps(query: String) {
        if (!::appList.isInitialized) return
        appList.removeAllViews()
        val filtered = apps.filter {
            it.packageName !in hiddenPackages &&
                (query.isBlank() || it.label.contains(query.trim(), ignoreCase = true))
        }
        filtered.forEach { app ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(5), dp(9), dp(8), dp(9))
                isClickable = true
                isFocusable = true
                setOnClickListener { launchApp(app.packageName) }
                setOnLongClickListener { showAppActions(app); true }
            }
            val icon = ImageView(this).apply {
                setImageDrawable(appIcon(app.packageName))
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(34), dp(34)))
            val name = TextView(this).apply {
                text = app.label
                textSize = 16f
                setTextColor(primaryText)
                setPadding(dp(14), 0, 0, 0)
                setShadowLayer(dp(4).toFloat(), 0f, dp(1).toFloat(), 0x99000000.toInt())
            }
            row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
            if (app.packageName in favoritePackages) {
                row.addView(TextView(this).apply {
                    text = "✦"
                    textSize = 15f
                    setTextColor(accentColor)
                    setPadding(dp(8), 0, dp(3), 0)
                })
            }
            appList.addView(row, LinearLayout.LayoutParams(-1, -2))
            appList.addView(View(this).apply {
                setBackgroundColor(0x44FFFFFF)
            }, LinearLayout.LayoutParams(dp(170), dp(1)))
        }
        if (filtered.isEmpty()) {
            appList.addView(TextView(this).apply {
                text = if (query.isBlank()) "No visible apps. Open settings to show them." else "No apps found"
                setTextColor(primaryText)
                setPadding(dp(4), dp(18), 0, dp(18))
            })
        }
    }

    private fun showAppActions(app: LaunchableApp) {
        val isFavorite = app.packageName in favoritePackages
        val isHidden = app.packageName in hiddenPackages
        val actions = listOf(
            if (isFavorite) "Remove from favourites" else "Add to favourites",
            if (isHidden) "Show in app list" else "Hide app"
        )
        AlertDialog.Builder(this)
            .setTitle(app.label)
            .setItems(actions.toTypedArray()) { _, which ->
                if (which == 0) {
                    if (isFavorite) favoritePackages.remove(app.packageName) else favoritePackages.add(app.packageName)
                    saveFavorites()
                } else {
                    if (isHidden) hiddenPackages.remove(app.packageName) else hiddenPackages.add(app.packageName)
                    saveHidden()
                }
                renderApps(search.text?.toString().orEmpty())
            }
            .show()
    }

    private fun showSettings() {
        val options = arrayOf("Accent colour", "Manage hidden apps", "Reset favourites")
        AlertDialog.Builder(this)
            .setTitle("NOVA settings")
            .setItems(options) { _, which ->
                when (which) {
                    0 -> showAccentPicker()
                    1 -> showHiddenApps()
                    2 -> AlertDialog.Builder(this)
                        .setTitle("Reset favourites?")
                        .setMessage("This restores the suggested ChatGPT, WhatsApp, Spotify and Camera shortcuts where available.")
                        .setNegativeButton("Cancel", null)
                        .setPositiveButton("Reset") { _, _ ->
                            prefs.edit().remove("favorites").apply()
                            favoritePackages.clear()
                            addDefaultFavoritesIfNeeded()
                            renderApps(search.text?.toString().orEmpty())
                        }.show()
                }
            }
            .show()
    }

    private fun showAccentPicker() {
        val names = accentOptions.keys.toTypedArray()
        val selected = names.indexOfFirst { accentOptions[it] == accentColor }.coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("Choose accent colour")
            .setSingleChoiceItems(names, selected) { dialog, which ->
                accentColor = accentOptions.getValue(names[which])
                prefs.edit().putString("accent", names[which]).apply()
                dialog.dismiss()
                recreate()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showHiddenApps() {
        val visibleApps = apps.filter { it.packageName != packageName }
        val labels = visibleApps.map { it.label }.toTypedArray()
        val checked = BooleanArray(visibleApps.size) { visibleApps[it].packageName in hiddenPackages }
        AlertDialog.Builder(this)
            .setTitle("Hidden apps — tick to hide")
            .setMultiChoiceItems(labels, checked) { _, which, isChecked ->
                val pkg = visibleApps[which].packageName
                if (isChecked) hiddenPackages.add(pkg) else hiddenPackages.remove(pkg)
                saveHidden()
            }
            .setPositiveButton("Done") { _, _ -> renderApps(search.text?.toString().orEmpty()) }
            .setNeutralButton("Show all") { _, _ ->
                hiddenPackages.clear()
                saveHidden()
                renderApps(search.text?.toString().orEmpty())
            }
            .show()
    }

    private fun appIcon(packageName: String) = try {
        packageManager.getApplicationIcon(packageName)
    } catch (_: Exception) {
        rounded(accentColor, dp(10))
    }

    private fun launchApp(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let { startActivity(it) }
            ?: Toast.makeText(this, "Couldn't open this app", Toast.LENGTH_SHORT).show()
    }

    private fun saveFavorites() {
        prefs.edit().putStringSet("favorites", favoritePackages.toSet()).apply()
    }

    private fun saveHidden() {
        prefs.edit().putStringSet("hidden", hiddenPackages.toSet()).apply()
    }

    private fun updateClock() {
        val now = Date()
        clockView.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        dateView.text = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now)
        clockView.postDelayed({ updateClock() }, 30_000)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
