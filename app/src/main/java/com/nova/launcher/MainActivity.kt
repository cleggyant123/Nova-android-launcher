package com.nova.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : Activity() {
    private val screenBackground = Color.rgb(16, 16, 20)
    private val primaryText = Color.rgb(242, 240, 248)
    private val secondaryText = Color.rgb(155, 151, 168)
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
    private lateinit var favoritesList: LinearLayout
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
        window.statusBarColor = screenBackground
        window.navigationBarColor = screenBackground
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
            setPadding(dp(22), dp(26), dp(22), dp(14))
            setBackgroundColor(screenBackground)
        }

        val topLine = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "N O V A"
            textSize = 14f
            letterSpacing = 0.22f
            setTextColor(accentColor)
            typeface = Typeface.DEFAULT_BOLD
        }
        topLine.addView(brand, LinearLayout.LayoutParams(0, -2, 1f))
        val settings = TextView(this).apply {
            text = "⚙"
            textSize = 23f
            gravity = Gravity.CENTER
            setTextColor(secondaryText)
            contentDescription = "NOVA settings"
            setPadding(dp(12), 0, dp(4), 0)
            setOnClickListener { showSettings() }
        }
        topLine.addView(settings)
        root.addView(topLine)

        clockView = TextView(this).apply {
            textSize = 54f
            setTextColor(primaryText)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
        }
        root.addView(clockView)

        dateView = TextView(this).apply {
            textSize = 14f
            setTextColor(secondaryText)
            setPadding(0, 0, 0, dp(18))
        }
        root.addView(dateView)

        val favoritesHeading = TextView(this).apply {
            text = "FAVOURITES"
            textSize = 11f
            letterSpacing = 0.16f
            setTextColor(secondaryText)
            setPadding(dp(2), 0, 0, dp(8))
        }
        root.addView(favoritesHeading)

        val favoritesScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
        }
        favoritesList = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        favoritesScroll.addView(favoritesList)
        root.addView(favoritesScroll, LinearLayout.LayoutParams(-1, dp(68)))

        search = EditText(this).apply {
            hint = "Search apps"
            setSingleLine(true)
            textSize = 16f
            setTextColor(primaryText)
            setHintTextColor(secondaryText)
            setPadding(dp(16), dp(11), dp(16), dp(11))
            setBackground(rounded(Color.rgb(30, 30, 36), dp(14)))
            addTextChangedListener(SimpleTextWatcher { renderApps(it) })
        }
        val searchParams = LinearLayout.LayoutParams(-1, -2)
        searchParams.topMargin = dp(16)
        root.addView(search, searchParams)

        val heading = TextView(this).apply {
            text = "ALL APPS"
            textSize = 11f
            letterSpacing = 0.16f
            setTextColor(secondaryText)
            setPadding(dp(2), dp(20), 0, dp(8))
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
        favoritesList.removeAllViews()
        val favorites = apps.filter { it.packageName in favoritePackages && it.packageName !in hiddenPackages }
        favorites.forEach { app ->
            val tile = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(dp(10), dp(4), dp(10), dp(4))
                isClickable = true
                isFocusable = true
                setOnClickListener { launchApp(app.packageName) }
                setOnLongClickListener { showAppActions(app); true }
            }
            val icon = ImageView(this).apply {
                setImageDrawable(appIcon(app.packageName))
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            tile.addView(icon, LinearLayout.LayoutParams(dp(32), dp(32)))
            val label = TextView(this).apply {
                text = app.label
                textSize = 10f
                setTextColor(secondaryText)
                maxLines = 1
                gravity = Gravity.CENTER
            }
            tile.addView(label, LinearLayout.LayoutParams(dp(58), -2))
            favoritesList.addView(tile)
        }
        if (favorites.isEmpty()) {
            favoritesList.addView(TextView(this).apply {
                text = "Long-press an app below to add it"
                textSize = 12f
                setTextColor(secondaryText)
                gravity = Gravity.CENTER_VERTICAL
            })
        }

        val filtered = apps.filter {
            it.packageName !in hiddenPackages &&
                (query.isBlank() || it.label.contains(query.trim(), ignoreCase = true))
        }
        filtered.forEach { app ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(4), dp(10), dp(8), dp(10))
                isClickable = true
                isFocusable = true
                setOnClickListener { launchApp(app.packageName) }
                setOnLongClickListener { showAppActions(app); true }
            }
            val icon = ImageView(this).apply {
                setImageDrawable(appIcon(app.packageName))
                scaleType = ImageView.ScaleType.FIT_CENTER
            }
            row.addView(icon, LinearLayout.LayoutParams(dp(38), dp(38)))
            val name = TextView(this).apply {
                text = app.label
                textSize = 16f
                setTextColor(primaryText)
                setPadding(dp(14), 0, 0, 0)
            }
            row.addView(name, LinearLayout.LayoutParams(0, -2, 1f))
            val marker = TextView(this).apply {
                text = if (app.packageName in favoritePackages) "★" else "›"
                textSize = 19f
                setTextColor(if (app.packageName in favoritePackages) accentColor else secondaryText)
            }
            row.addView(marker)
            appList.addView(row, LinearLayout.LayoutParams(-1, -2))
            appList.addView(View(this).apply {
                setBackgroundColor(Color.rgb(39, 38, 46))
            }, LinearLayout.LayoutParams(-1, dp(1)))
        }
        if (filtered.isEmpty()) {
            appList.addView(TextView(this).apply {
                text = if (query.isBlank()) "All apps are hidden. Open settings to show them." else "No apps found"
                setTextColor(secondaryText)
                setPadding(dp(4), dp(20), 0, dp(20))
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
        dateView.text = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(now)
        clockView.postDelayed({ updateClock() }, 30_000)
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
