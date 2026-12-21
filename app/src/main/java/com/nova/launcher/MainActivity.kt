package com.nova.launcher

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.AlarmClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class MainActivity : Activity() {
    private val primaryText = Color.rgb(244, 243, 241)
    private val prefs by lazy { getSharedPreferences("nova_settings", MODE_PRIVATE) }
    private lateinit var pager: FrameLayout
    private lateinit var favoritesList: LinearLayout
    private lateinit var allAppsList: LinearLayout
    private lateinit var search: EditText
    private lateinit var clockView: TextView
    private lateinit var dateView: TextView
    private lateinit var weatherView: TextView
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingSearch: Runnable? = null
    private var apps: List<LaunchableApp> = emptyList()
    private var favoritePackages = linkedSetOf<String>()
    private var hiddenPackages = linkedSetOf<String>()
    private var showingAllApps = false
    private var downX = 0f
    private var downY = 0f

    data class LaunchableApp(val label: String, val packageName: String)

    override fun dispatchTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) { downX = event.x; downY = event.y }
        if (event.actionMasked == MotionEvent.ACTION_UP) {
            val dx = event.x - downX
            val dy = event.y - downY
            val swipe = abs(dx) > dp(65) && abs(dx) > abs(dy) * 1.2f
            val result = super.dispatchTouchEvent(event)
            if (swipe) {
                if (dx > 0 && !showingAllApps) showAllAppsPage()
                else if (dx < 0 && showingAllApps) showHomePage()
            }
            return result
        }
        return super.dispatchTouchEvent(event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        favoritePackages = prefs.getStringSet("favorites", emptySet())?.toMutableSet()?.toCollection(LinkedHashSet())?.take(8)?.toCollection(LinkedHashSet()) ?: linkedSetOf()
        hiddenPackages = prefs.getStringSet("hidden", emptySet())?.toMutableSet()?.toCollection(LinkedHashSet()) ?: linkedSetOf()
        window.statusBarColor = Color.rgb(25, 26, 29)
        window.navigationBarColor = Color.rgb(15, 15, 17)
        buildScreen()
        loadApps()
        renderFavorites()
        renderAllApps("")
        updateClock()
        updateWeather()
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 410)
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 410 && grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED) updateWeather()
        else if (::weatherView.isInitialized) weatherView.text = "LOCATION OFF"
    }

    override fun onResume() {
        super.onResume()
        if (::favoritesList.isInitialized) {
            loadApps()
            renderFavorites()
            renderAllApps(search.text?.toString().orEmpty())
        }
    }

    private fun buildScreen() {
        // Use real, separate full-screen views for the wallpaper and star overlay.
        // This avoids LayerDrawable bounds/gravity issues on some Android launchers.
        val root = FrameLayout(this).apply { isClickable = true; setBackgroundColor(Color.TRANSPARENT) }
        val wallpaperView = ImageView(this).apply {
            setImageDrawable(resources.getDrawable(R.drawable.nova_wallpaper, theme))
            scaleType = ImageView.ScaleType.CENTER_CROP
            adjustViewBounds = false
            visibility = View.VISIBLE
            alpha = 1f
            setBackgroundColor(Color.TRANSPARENT)
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        root.addView(wallpaperView, FrameLayout.LayoutParams(-1, -1))
        val starsOverlay = View(this).apply {
            background = FamilyStarsDrawable()
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        root.addView(starsOverlay, FrameLayout.LayoutParams(-1, -1))

        pager = FrameLayout(this).apply { setBackgroundColor(Color.TRANSPARENT) }
        val home = LinearLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(30), dp(24), dp(16))
        }

        // Keep the NOVA wordmark anchored in the top-right corner.
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP or Gravity.END
        }
        topBar.addView(TextView(this).apply {
            text = "N O V A"
            textSize = 14f
            letterSpacing = .22f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            gravity = Gravity.TOP or Gravity.END
            setShadowLayer(dp(5).toFloat(), 0f, dp(1).toFloat(), 0x99000000.toInt())
        })
        home.addView(topBar)

        val clockColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        clockView = TextView(this).apply {
            textSize = 58f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            letterSpacing = .035f
            setShadowLayer(dp(9).toFloat(), 0f, dp(2).toFloat(), 0x99000000.toInt())
            isClickable = true
            isFocusable = true
            contentDescription = "Open clock and alarms"
            setOnClickListener { openClock() }
        }
        dateView = TextView(this).apply {
            textSize = 12f
            letterSpacing = .08f
            setTextColor(Color.rgb(232, 230, 228))
            setShadowLayer(dp(4).toFloat(), 0f, dp(1).toFloat(), 0x99000000.toInt())
        }
        clockColumn.addView(clockView)
        weatherView = TextView(this).apply {
            text = "12°  •  WEATHER"; textSize = 11f; letterSpacing = .10f
            setTextColor(Color.rgb(224, 222, 219)); gravity = Gravity.CENTER
            setPadding(dp(13), dp(10), dp(13), dp(10))
            background = rounded(0x8834383B.toInt(), dp(13))
            compoundDrawablePadding = dp(8)
            val blackSun = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.rgb(12, 13, 15))
                setStroke(dp(2), Color.rgb(126, 126, 128))
            }
            blackSun.setBounds(0, 0, dp(15), dp(15))
            setCompoundDrawables(blackSun, null, null, null)
            isClickable = true
            isFocusable = true
            contentDescription = "Weather. Tap for details and refresh."
            setOnClickListener { openWeatherReport() }
        }

        val infoRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        infoRow.addView(clockColumn, LinearLayout.LayoutParams(0, -2, 1f))
        val weatherParams = LinearLayout.LayoutParams(-2, -2)
        weatherParams.rightMargin = dp(2)
        infoRow.addView(weatherView, weatherParams)

        // Clock, weather and date sit together lower on the home screen.
        val breathingSpace = View(this)
        home.addView(breathingSpace, LinearLayout.LayoutParams(1, 0, .34f))
        home.addView(infoRow)
        val dateParams = LinearLayout.LayoutParams(-1, -2)
        dateParams.bottomMargin = dp(12)
        home.addView(dateView, dateParams)

        favoritesList = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.START
        }
        home.addView(favoritesList, LinearLayout.LayoutParams(-1, -2))
        home.addView(View(this), LinearLayout.LayoutParams(1, 0, .60f))

        val allPage = LinearLayout(this).apply {
            setBackgroundColor(Color.TRANSPARENT)
            visibility = View.GONE
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(28), dp(24), dp(12))
        }
        val allHeader = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        allHeader.addView(TextView(this).apply {
            text = "ALL APPS"
            textSize = 14f
            letterSpacing = .20f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        allHeader.addView(TextView(this).apply {
            text = "N O V A"
            textSize = 12f
            letterSpacing = .18f
            setTextColor(Color.WHITE)
        })
        allPage.addView(allHeader)
        search = EditText(this).apply {
            hint = "Search apps"
            setSingleLine(true)
            textSize = 15f
            setTextColor(primaryText)
            setHintTextColor(Color.LTGRAY)
            setPadding(dp(14), dp(10), dp(14), dp(10))
            setBackground(rounded(0x66505050, dp(16)))
            addTextChangedListener(SimpleTextWatcher { query ->
                pendingSearch?.let { mainHandler.removeCallbacks(it) }
                val task = Runnable { renderAllApps(query) }
                pendingSearch = task
                mainHandler.postDelayed(task, 140)
            })
        }
        val searchParams = LinearLayout.LayoutParams(-1, -2)
        searchParams.topMargin = dp(20)
        searchParams.bottomMargin = dp(10)
        allPage.addView(search, searchParams)
        val scroll = ScrollView(this).apply { isVerticalScrollBarEnabled = false }
        allAppsList = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(allAppsList)
        allPage.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        pager.addView(home, FrameLayout.LayoutParams(-1, -1))
        pager.addView(allPage, FrameLayout.LayoutParams(-1, -1))
        root.addView(pager, FrameLayout.LayoutParams(-1, -1))

        setContentView(root)
    }

    private fun loadApps() {
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = packageManager.queryIntentActivities(intent, PackageManager.MATCH_ALL)
        apps = resolved.map { LaunchableApp(it.loadLabel(packageManager).toString(), it.activityInfo.packageName) }
            .distinctBy { it.packageName }
            .filter { it.packageName != packageName }
            .sortedBy { it.label.lowercase(Locale.getDefault()) }

        // Keep eight home-screen favourites populated. Existing choices stay first;
        // unused slots are filled with installed apps and can be changed by long-press.
        val installedPackages = apps.map { it.packageName }.toSet()
        favoritePackages.retainAll(installedPackages)
        for (app in apps) {
            if (favoritePackages.size >= 8) break
            if (app.packageName !in hiddenPackages) favoritePackages.add(app.packageName)
        }
        favoritePackages = favoritePackages.take(8).toCollection(LinkedHashSet())
        prefs.edit().putStringSet("favorites", favoritePackages.toSet()).apply()
    }

    private fun renderFavorites() {
        favoritesList.removeAllViews()
        val chosen = apps.filter { it.packageName in favoritePackages }.take(8)
        chosen.forEach { app -> favoritesList.addView(appRow(app, true), LinearLayout.LayoutParams(-1, -2)) }
        if (chosen.isEmpty()) {
            favoritesList.addView(TextView(this).apply {
                text = "Long-press an app on the next page to add a favourite"
                textSize = 13f
                setTextColor(Color.LTGRAY)
            })
        }
    }

    private fun renderAllApps(query: String) {
        if (!::allAppsList.isInitialized) return
        allAppsList.removeAllViews()
        val available = apps.filter { it.packageName !in hiddenPackages && it.packageName !in favoritePackages &&
            (query.isBlank() || it.label.contains(query.trim(), true)) }
        val groups = listOf(
            "SOCIAL" to listOf("instagram","facebook","tiktok","snapchat","reddit","threads","pinterest"),
            "FINANCE" to listOf("bank","finance","paypal","monzo","revolut","wallet","trading"),
            "GAMES" to listOf("game","xbox","steam","roblox","minecraft","clash"),
            "COMMUNICATION" to listOf("whatsapp","telegram","signal","messenger","discord","phone","zoom"),
            "ENTERTAINMENT" to listOf("youtube","netflix","prime video","disney","spotify","music","twitch"),
            "PRODUCTIVITY" to listOf("calendar","docs","sheets","drive","office","outlook","gmail","notes"),
            "SHOPPING" to listOf("amazon","ebay","shop","store","etsy","vinted"),
            "TRAVEL" to listOf("maps","uber","train","flight","booking","airbnb"),
            "HEALTH & FITNESS" to listOf("health","fitness","strava","gym","fitbit","workout")
        )
        val assigned = linkedSetOf<String>()
        groups.forEach { (title, keys) ->
            val matched = available.filter { app ->
                val value = (app.label + " " + app.packageName).lowercase(Locale.getDefault())
                app.packageName !in assigned && keys.any { value.contains(it) }
            }
            if (matched.isNotEmpty()) {
                addCategoryHeading(title)
                addAppTileRows(matched)
                assigned.addAll(matched.map { it.packageName })
            }
        }
        val other = available.filter { it.packageName !in assigned }
        if (other.isNotEmpty()) { addCategoryHeading("OTHER APPS"); addAppTileRows(other) }
    }

    private fun addCategoryHeading(title: String) {
        allAppsList.addView(TextView(this).apply {
            text = title; textSize = 10f; letterSpacing = .20f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.rgb(202, 199, 195)); setPadding(dp(2), dp(15), 0, dp(9))
        }, LinearLayout.LayoutParams(-1, -2))
    }

    private fun addAppTileRows(group: List<LaunchableApp>) {
        group.chunked(3).forEach { chunk ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.TOP }
            repeat(3) { index ->
                val app = chunk.getOrNull(index)
                val tile = if (app == null) View(this) else appTile(app)
                val params = LinearLayout.LayoutParams(0, dp(92), 1f)
                params.setMargins(dp(3), dp(3), dp(3), dp(3))
                row.addView(tile, params)
            }
            allAppsList.addView(row, LinearLayout.LayoutParams(-1, -2))
        }
    }

    private fun appTile(app: LaunchableApp): View = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER
        setPadding(dp(4), dp(7), dp(4), dp(6)); background = rounded(0x5544474A, dp(14))
        isClickable = true; isFocusable = true
        setOnClickListener { launchApp(app.packageName) }
        setOnLongClickListener { showAppActions(app); true }
        addView(ImageView(this@MainActivity).apply {
            setImageDrawable(appIcon(app.packageName)); scaleType = ImageView.ScaleType.FIT_CENTER
        }, LinearLayout.LayoutParams(dp(38), dp(38)))
        addView(TextView(this@MainActivity).apply {
            text = app.label; textSize = 10.5f; gravity = Gravity.CENTER; maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            setTextColor(Color.WHITE); setPadding(0, dp(5), 0, 0)
        }, LinearLayout.LayoutParams(-1, -2))
    }

    private fun appRow(app: LaunchableApp, favourite: Boolean): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(4), dp(5), dp(8), dp(5))
            isClickable = true
            isFocusable = true
            setOnClickListener { launchApp(app.packageName) }
            setOnLongClickListener { showAppActions(app); true }
        }
        val icon = ImageView(this).apply {
            val drawable = appIcon(app.packageName)
            if (favourite) {
                drawable.mutate().colorFilter = ColorMatrixColorFilter(ColorMatrix().apply { setSaturation(0f) })
            }
            setImageDrawable(drawable)
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        row.addView(icon, LinearLayout.LayoutParams(dp(if (favourite) 30 else 34), dp(if (favourite) 30 else 34)))
        row.addView(TextView(this).apply {
            text = app.label
            textSize = if (favourite) 17f else 16f
            letterSpacing = if (favourite) .035f else 0f
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            letterSpacing = if (favourite) .075f else .045f
            setTextColor(Color.WHITE)
            setPadding(dp(14), 0, 0, 0)
            setShadowLayer(dp(4).toFloat(), 0f, dp(1).toFloat(), 0xAA000000.toInt())
        }, LinearLayout.LayoutParams(0, -2, 1f))
        return row
    }

    private fun showAppActions(app: LaunchableApp) {
        val isFavorite = app.packageName in favoritePackages
        val actions = arrayOf(if (isFavorite) "Remove from favourites" else "Add to favourites", "Hide from all apps")
        AlertDialog.Builder(this).setTitle(app.label).setItems(actions) { _, which ->
            if (which == 0) {
                if (isFavorite) favoritePackages.remove(app.packageName)
                else if (favoritePackages.size >= 8) {
                    Toast.makeText(this, "NOVA allows a maximum of 8 favourites", Toast.LENGTH_LONG).show()
                } else favoritePackages.add(app.packageName)
                prefs.edit().putStringSet("favorites", favoritePackages.toSet()).apply()
                renderFavorites()
                renderAllApps(search.text?.toString().orEmpty())
            } else {
                hiddenPackages.add(app.packageName)
                prefs.edit().putStringSet("hidden", hiddenPackages.toSet()).apply()
                renderAllApps(search.text?.toString().orEmpty())
            }
        }.show()
    }

    private fun appIcon(packageName: String): Drawable = try {
        packageManager.getApplicationIcon(packageName)
    } catch (_: Exception) {
        rounded(Color.GRAY, dp(9))
    }

    private fun launchApp(packageName: String) {
        packageManager.getLaunchIntentForPackage(packageName)?.let { startActivity(it) }
            ?: Toast.makeText(this, "Couldn't open this app", Toast.LENGTH_SHORT).show()
    }

    private fun showAllAppsPage() {
        if (showingAllApps) return
        showingAllApps = true
        pager.animate().cancel()
        pager.translationX = 0f
        pager.getChildAt(0).visibility = View.GONE
        pager.getChildAt(1).visibility = View.VISIBLE
    }

    private fun showHomePage() {
        if (!showingAllApps) return
        showingAllApps = false
        pager.animate().cancel()
        pager.translationX = 0f
        pager.getChildAt(1).visibility = View.GONE
        pager.getChildAt(0).visibility = View.VISIBLE
    }

    private fun openClock() {
        try {
            startActivity(Intent(AlarmClock.ACTION_SHOW_ALARMS))
        } catch (_: Exception) {
            try {
                startActivity(Intent(AlarmClock.ACTION_SET_ALARM))
            } catch (_: Exception) {
                Toast.makeText(this, "Clock app unavailable", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun openWeatherReport() {
        // Android has no universal weather-report intent. Open Google's full
        // weather search/report, using the device's last known location when available.
        val reportUrl = try {
            if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                val manager = getSystemService(LOCATION_SERVICE) as LocationManager
                val location = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                    .firstNotNullOfOrNull { provider ->
                        try { if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider) else null }
                        catch (_: SecurityException) { null }
                    }
                if (location != null) {
                    "https://www.google.com/search?q=weather+" + location.latitude + "," + location.longitude
                } else {
                    "https://www.google.com/search?q=weather+near+me"
                }
            } else {
                "https://www.google.com/search?q=weather+near+me"
            }
        } catch (_: Exception) {
            "https://www.google.com/search?q=weather+near+me"
        }

        try {
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(reportUrl)))
        } catch (_: Exception) {
            Toast.makeText(this, "No app available to open the weather report", Toast.LENGTH_LONG).show()
        }
    }

    private fun updateClock() {
        val now = Date()
        clockView.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
        dateView.text = SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(now)
        clockView.postDelayed({ updateClock() }, 30_000)
    }

    private fun updateWeather() {
        if (!::weatherView.isInitialized) return
        if (checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            weatherView.text = "WEATHER"; return
        }
        weatherView.text = "SCANNING"
        Thread {
            try {
                val manager = getSystemService(LOCATION_SERVICE) as LocationManager
                val location: Location? = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
                    .firstNotNullOfOrNull { provider ->
                        try { if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider) else null }
                        catch (_: SecurityException) { null }
                    }
                if (location == null) { runOnUiThread { weatherView.text = "NO SIGNAL" }; return@Thread }
                val endpoint = "https://api.open-meteo.com/v1/forecast?latitude=" + location.latitude +
                    "&longitude=" + location.longitude + "&current=temperature_2m,weather_code&timezone=auto"
                val connection = URL(endpoint).openConnection().apply { connectTimeout = 5000; readTimeout = 5000 }
                val json = JSONObject(connection.getInputStream().bufferedReader().use { it.readText() })
                val current = json.getJSONObject("current")
                val temp = current.getDouble("temperature_2m").toInt()
                val code = current.getInt("weather_code")
                val condition = when (code) {
                    0 -> "CLEAR"; 1, 2 -> "HAZE"; 3 -> "OVERCAST"; 45, 48 -> "DUST HAZE"
                    in 51..67 -> "DRIZZLE"; in 71..86 -> "FROST"; in 95..99 -> "STORM"
                    else -> "ATMOSPHERIC"
                }
                runOnUiThread { weatherView.text = temp.toString() + "°  •  " + condition }
            } catch (_: Exception) { runOnUiThread { weatherView.text = "SIGNAL LOST" } }
        }.start()
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
