package com.nova.launcher

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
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
    private var apps: List<LaunchableApp> = emptyList()
    private var favoritePackages = linkedSetOf<String>()
    private var hiddenPackages = linkedSetOf<String>()
    private var showingAllApps = false
    private var downX = 0f
    private var downY = 0f

    data class LaunchableApp(val label: String, val packageName: String)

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
        val root = object : FrameLayout(this) {
            private var gestureStartX = 0f
            private var gestureStartY = 0f
            private var trackingHorizontalSwipe = false

            init {
                isClickable = true
                isFocusable = true
            }

            override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> {
                        gestureStartX = event.x
                        gestureStartY = event.y
                        trackingHorizontalSwipe = false
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = event.x - gestureStartX
                        val dy = event.y - gestureStartY
                        if (abs(dx) > dp(28) && abs(dx) > abs(dy) * 1.2f) {
                            trackingHorizontalSwipe = true
                            return true
                        }
                    }
                }
                return super.onInterceptTouchEvent(event)
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN -> return true
                    MotionEvent.ACTION_MOVE -> return true
                    MotionEvent.ACTION_UP -> {
                        val dx = event.x - gestureStartX
                        val dy = event.y - gestureStartY
                        if (trackingHorizontalSwipe && abs(dx) > dp(65) && abs(dx) > abs(dy) * 1.2f) {
                            if (dx > 0 && !showingAllApps) showAllAppsPage()
                            else if (dx < 0 && showingAllApps) showHomePage()
                        }
                        trackingHorizontalSwipe = false
                        performClick()
                        return true
                    }
                    MotionEvent.ACTION_CANCEL -> {
                        trackingHorizontalSwipe = false
                        return true
                    }
                }
                return true
            }

            override fun performClick(): Boolean {
                super.performClick()
                return true
            }
        }.apply {
            setBackgroundColor(Color.TRANSPARENT)
        }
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

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP or Gravity.CENTER_VERTICAL
        }
        val clockColumn = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        clockView = TextView(this).apply {
            textSize = 58f
            setTextColor(Color.WHITE)
            typeface = Typeface.create("sans-serif-light", Typeface.NORMAL)
            letterSpacing = .035f
            setShadowLayer(dp(9).toFloat(), 0f, dp(2).toFloat(), 0x99000000.toInt())
        }
        dateView = TextView(this).apply {
            textSize = 12f
            letterSpacing = .08f
            setTextColor(Color.rgb(232, 230, 228))
            setShadowLayer(dp(4).toFloat(), 0f, dp(1).toFloat(), 0x99000000.toInt())
        }
        clockColumn.addView(clockView)
        clockColumn.addView(dateView)
        header.addView(clockColumn, LinearLayout.LayoutParams(0, -2, 1f))
        header.addView(TextView(this).apply {
            text = "N O V A"
            textSize = 14f
            letterSpacing = .22f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(Color.WHITE)
            gravity = Gravity.TOP or Gravity.END
            setShadowLayer(dp(5).toFloat(), 0f, dp(1).toFloat(), 0x99000000.toInt())
        })
        home.addView(header)

        val breathingSpace = View(this)
        home.addView(breathingSpace, LinearLayout.LayoutParams(1, 0, .40f))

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
            addTextChangedListener(SimpleTextWatcher { renderAllApps(it) })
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
        apps.filter { it.packageName !in hiddenPackages && it.packageName !in favoritePackages &&
            (query.isBlank() || it.label.contains(query.trim(), true)) }
            .forEach { app -> allAppsList.addView(appRow(app, false), LinearLayout.LayoutParams(-1, -2)) }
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
        showingAllApps = true
        pager.animate().translationX(-dp(8).toFloat()).setDuration(90).withEndAction {
            pager.translationX = 0f
            pager.getChildAt(0).visibility = View.GONE
            pager.getChildAt(1).visibility = View.VISIBLE
        }.start()
    }

    private fun showHomePage() {
        showingAllApps = false
        pager.getChildAt(1).visibility = View.GONE
        pager.getChildAt(0).visibility = View.VISIBLE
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
