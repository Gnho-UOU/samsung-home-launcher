package dev.home.samsungtv

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.Shader
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.Network
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Executors

// shortcut: laid out in pixels for a 1920x1080 UI, which this stick uses; scale the root for other sizes.
class MainActivity : Activity() {

    private class App(val component: ComponentName, val name: String, val face: Bitmap) {
        val id: String get() = component.packageName
    }

    private class Look(val name: String, val face: Int)

    // Separate threads, so that neither the app list nor a slow weather answer holds back the wallpaper.
    private val pictures = Executors.newSingleThreadExecutor()
    private val appList = Executors.newSingleThreadExecutor()
    private val net = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("home", Context.MODE_PRIVATE) }
    private val fonts by lazy { Fonts(this) }
    private val weather by lazy { WeatherSource(this) }
    private val greetings by lazy { readGreetings() }

    private lateinit var stage: FrameLayout
    private lateinit var home: FrameLayout
    private lateinit var lead: LeadView
    private lateinit var shelf: FrameLayout
    private lateinit var corners: CornersView
    private lateinit var menu: LinearLayout
    private lateinit var homeButton: MenuButton
    private lateinit var appsButton: MenuButton
    private lateinit var wifiButton: MenuButton
    private lateinit var allApps: FrameLayout
    private lateinit var grid: FrameLayout

    private var apps = emptyList<App>()
    private var light: Light? = null
    private var greetingSlot = -1
    private var greeting = ""
    private var appsOpen = false

    // ---- lifecycle

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        buildViews()
        registerReceiver(onPackages, IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED); addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED); addDataScheme("package")
        })
        loadApps()
    }

    override fun onDestroy() {
        unregisterReceiver(onPackages)
        listOf(pictures, appList, net).forEach { it.shutdownNow() }
        super.onDestroy()
    }

    override fun onStart() {
        super.onStart()
        registerReceiver(onTick, IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK); addAction(Intent.ACTION_TIME_CHANGED); addAction(Intent.ACTION_TIMEZONE_CHANGED)
        })
        val cm = getSystemService(ConnectivityManager::class.java)
        wifiButton.faded = cm.activeNetwork == null
        cm.registerDefaultNetworkCallback(onNetwork, Handler(Looper.getMainLooper()))
        greetingSlot = -1 // a new greeting each time the home screen comes back
        tick()
    }

    override fun onStop() {
        unregisterReceiver(onTick)
        getSystemService(ConnectivityManager::class.java).unregisterNetworkCallback(onNetwork)
        super.onStop()
    }

    override fun onNewIntent(intent: Intent?) { // Home pressed while already here
        super.onNewIntent(intent)
        goHome(0)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { // a home screen never exits
        if (appsOpen) goHome(shelf.childCount - 1) else if (menu.hasFocus()) goHome(0)
    }

    private fun receiver(block: () -> Unit) = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = block()
    }

    private val onTick = receiver { tick() }
    private val onPackages = receiver { loadApps() }
    private val onNetwork = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(n: Network) { wifiButton.faded = false; tick() }
        override fun onLost(n: Network) { wifiButton.faded = true }
    }

    // ---- layout

    private fun buildViews() {
        val root = FrameLayout(this).apply { clipChildren = false }
        stage = FrameLayout(this)

        lead = LeadView(this, fonts)
        shelf = FrameLayout(this).apply { background = glass(0x9E0E1420.toInt(), 64f) }
        home = FrameLayout(this).apply {
            forceHasOverlappingRendering(false) // fades without a full-screen layer
            addView(lead, FrameLayout.LayoutParams(1200, 390).apply { topMargin = LeadView.TOP })
            addView(shelf, FrameLayout.LayoutParams(1808, 282).apply { leftMargin = 56; topMargin = SHELF_TOP })
        }

        grid = FrameLayout(this)
        allApps = FrameLayout(this).apply {
            forceHasOverlappingRendering(false)
            setBackgroundColor(0xC7080C13.toInt())
            visibility = View.GONE
            addView(ScrollView(context).apply { // starts below the menu, so that rows never slide under it
                isVerticalScrollBarEnabled = false; isFocusable = false
                addView(grid, ViewGroup.LayoutParams(MATCH, WRAP))
            }, full().apply { topMargin = GRID_TOP })
        }

        corners = CornersView(this, fonts, getDrawable(R.drawable.samsung)!!)
        val saver = button("화면 보호기", R.drawable.ic_saver, null, 67) {
            open(Intent().setClassName("com.android.systemui", "com.android.systemui.Somnambulator"))
        }
        homeButton = button("홈", R.drawable.ic_home, R.drawable.ic_home_on) { goHome(0) }.apply { current = true }
        appsButton = button("모든 앱", R.drawable.ic_apps, R.drawable.ic_apps_on) { if (appsOpen) focusGrid() else openAllApps() }
        wifiButton = button("Wi-Fi", R.drawable.ic_wifi, null) { open(Intent(Settings.ACTION_WIFI_SETTINGS)) }
        val gear = button("설정", R.drawable.ic_settings, null) { open(Intent(Settings.ACTION_SETTINGS)) }
        // The ends of the menu are ends: without this, focus drops to the shelf.
        saver.id = View.generateViewId(); saver.nextFocusLeftId = saver.id
        gear.id = View.generateViewId(); gear.nextFocusRightId = gear.id
        menu = LinearLayout(this).apply {
            clipChildren = false
            descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS // until the shelf has taken the first focus
            addView(capsule(saver), LinearLayout.LayoutParams(WRAP, WRAP).apply { marginEnd = 14 })
            addView(capsule(homeButton, appsButton, wifiButton, gear))
        }
        menu.viewTreeObserver.addOnGlobalFocusChangeListener(ViewTreeObserver.OnGlobalFocusChangeListener { _, _ ->
            homeButton.invalidate(); appsButton.invalidate() // they look different while the menu is in use
        })

        listOf(stage, home, allApps).forEach { root.addView(it, full()) }
        root.addView(corners, FrameLayout.LayoutParams(MATCH, 130))
        root.addView(menu, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = 36 })
        setContentView(root)
    }

    private fun glass(color: Int, radius: Float) = GradientDrawable().apply {
        setColor(color); cornerRadius = radius; setStroke(2, 0x21FFFFFF)
    }

    private fun button(label: String, icon: Int, filled: Int?, width: Int = 92, action: () -> Unit) =
        MenuButton(this, fonts, label, getDrawable(icon)!!, filled?.let { getDrawable(it) }, width)
            .apply { setOnClickListener { action() } }

    private fun capsule(vararg buttons: View) = LinearLayout(this).apply {
        clipChildren = false; clipToPadding = false
        background = glass(0x8C080C14.toInt(), 40f)
        setPadding(6, 6, 6, 6)
        buttons.forEach { addView(it) }
    }

    private fun full() = FrameLayout.LayoutParams(MATCH, MATCH)
    private fun at(x: Int, y: Int) = FrameLayout.LayoutParams(WRAP, WRAP).apply { leftMargin = x; topMargin = y }

    // ---- clock, greeting, weather, wallpaper

    private fun tick() {
        val now = LocalDateTime.now()
        val slot = greetings.slotStart(now.hour)
        if (slot != greetingSlot) {
            greetingSlot = slot
            greeting = greetings.pick(now.hour, now.dayOfWeek.value >= 6, prefs.getString("greeting", null))
            prefs.edit().putString("greeting", greeting).apply()
        }
        lead.time = now.format(TIME)
        lead.date = now.format(DATE)
        lead.greeting = "${greetings.name}, $greeting"
        lead.refresh()
        showWeather()
        showLight(lightFor(now.hour))
        net.execute {
            weather.refresh(System.currentTimeMillis())
            runOnUiThread { showWeather() }
        }
    }

    private fun showWeather() {
        val w = weather.cached(System.currentTimeMillis())
        corners.show(w, w?.let { getDrawable(iconOf(it)) })
    }

    private fun iconOf(w: Weather) = when (w.sky) {
        Sky.CLEAR -> if (w.isDay) R.drawable.w_sun else R.drawable.w_moon
        Sky.PARTLY -> if (w.isDay) R.drawable.w_partly_day else R.drawable.w_partly_night
        Sky.CLOUDY -> R.drawable.w_cloud
        Sky.FOG -> R.drawable.w_fog
        Sky.DRIZZLE, Sky.RAIN -> R.drawable.w_rain
        Sky.SNOW -> R.drawable.w_snow
        Sky.THUNDER -> R.drawable.w_thunder
    }

    private fun showLight(next: Light) {
        if (next == light) return
        val first = light == null
        light = next
        val id = when (next) {
            Light.MORNING -> R.drawable.bg_morning
            Light.DAY -> R.drawable.bg_day
            Light.EVENING -> R.drawable.bg_evening
            Light.NIGHT -> R.drawable.bg_night
        }
        pictures.execute {
            val b = BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply {
                inScaled = false
                inPreferredConfig = Bitmap.Config.HARDWARE // goes to the GPU here, not during the animation
            })
            runOnUiThread {
                val v = ImageView(this).apply { setImageBitmap(b); scaleType = ImageView.ScaleType.FIT_XY; alpha = 0f }
                stage.addView(v, full())
                v.animate().alpha(1f).setDuration(if (first) 250 else 2500).withEndAction {
                    stage.indexOfChild(v).let { if (it > 0) stage.removeViews(0, it) } // drop the pictures this one hides
                }
            }
        }
    }

    // ---- apps

    private fun loadApps() = appList.execute {
        val q = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER)
        val pinned = pins
        val (first, rest) = packageManager.queryIntentActivities(q, 0)
            .filter { it.activityInfo.packageName != packageName && it.activityInfo.name !in HIDDEN }
            .partition { it.activityInfo.packageName in pinned }
        val shown = first.map(::readApp)
        runOnUiThread { // the shelf does not wait for the other apps
            apps = shown + apps.filter { it.id !in pins }
            fillShelf()
        }
        val all = (shown + rest.map(::readApp)).sortedWith(appOrder(KNOWN.keys.toList(), App::id, App::name))
        runOnUiThread {
            apps = all
            fillGrid() // ahead of time, so that the page opens without a pause
        }
    }

    private fun readApp(r: ResolveInfo): App {
        val info = r.activityInfo
        val look = KNOWN[info.packageName]
        val out = Bitmap.createBitmap(FACE, FACE, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        c.drawPath(squircle(FACE.toFloat()), paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        c.drawBitmap(if (look != null) picture(look.face) else systemFace(r), null, Rect(0, 0, FACE, FACE), paint)
        val name = look?.name ?: r.loadLabel(packageManager).toString()
        return App(ComponentName(info.packageName, info.name), name, out.copy(Bitmap.Config.HARDWARE, false) ?: out)
    }

    private fun picture(id: Int) =
        BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inScaled = false })

    /** A full square made from the icon of an app that has no picture here. */
    private fun systemFace(r: ResolveInfo): Bitmap {
        val icon = r.loadIcon(packageManager)
        val out = Bitmap.createBitmap(FACE, FACE, Bitmap.Config.ARGB_8888)
        val c = Canvas(out)
        if (icon is AdaptiveIconDrawable) { // its layers are half as large again as the visible part
            val over = FACE / 4
            listOfNotNull(icon.background, icon.foreground).forEach { it.setBounds(-over, -over, FACE + over, FACE + over); it.draw(c) }
            return out
        }
        icon.setBounds(0, 0, FACE, FACE); icon.draw(c)
        if (Color.alpha(out.getPixel(3, 3)) == 255) return out // already a full square
        out.eraseColor(0xFF2C3850.toInt())
        val gap = FACE * 14 / 100
        icon.setBounds(gap, gap, FACE - gap, FACE - gap); icon.draw(c)
        return out
    }

    private var pins: List<String>
        get() = prefs.getString("shelf", null)?.split("\n")?.filter { it.isNotEmpty() } ?: KNOWN.keys.take(SHELF_MAX)
        set(v) = prefs.edit().putString("shelf", v.joinToString("\n")).apply()

    private fun icon(app: App, size: Int) = IconView(this, size, fonts, app.face, app.name).apply {
        setOnClickListener { open(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER).setComponent(app.component)) }
    }

    private val appsFace by lazy {
        Bitmap.createBitmap(FACE, FACE, Bitmap.Config.ARGB_8888).also { b ->
            val c = Canvas(b)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(FACE * .3f, 0f, FACE * .7f, FACE.toFloat(),
                    0xFF52637F.toInt(), 0xFF303D55.toInt(), Shader.TileMode.CLAMP)
            }
            c.drawPath(squircle(FACE.toFloat()), paint)
            val gap = FACE * 29 / 100
            getDrawable(R.drawable.ic_apps)!!.apply { setBounds(gap, gap, FACE - gap, FACE - gap) }.draw(c)
        }
    }

    private fun fillShelf() {
        val focused = shelf.indexOfChild(shelf.focusedChild)
        shelf.removeAllViews()
        val icons = pins.mapNotNull { p -> apps.find { it.id == p } }.map { icon(it, 144) } +
            IconView(this, 144, fonts, appsFace, "모든 앱").apply { setOnClickListener { openAllApps() } }
        val left = 40 + (SHELF_MAX + 1 - icons.size) * 176 / 2 // a shorter row stays in the middle
        icons.forEachIndexed { i, v -> shelf.addView(v, at(left + i * 176 - IconView.PAD, 40 - IconView.PAD)) }
        if (!appsOpen && !menu.hasFocus()) shelf.getChildAt(focused.coerceIn(0, icons.lastIndex)).requestFocus()
        menu.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
    }

    private fun fillGrid() {
        val focused = grid.indexOfChild(grid.focusedChild)
        grid.removeAllViews()
        apps.forEachIndexed { i, app ->
            val v = icon(app, 156)
            v.setOnLongClickListener { togglePin(app); true }
            grid.addView(v, at(112 + i % 8 * 220 - IconView.PAD, 278 - GRID_TOP + i / 8 * 330 - IconView.PAD))
        }
        val hint = TextView(this).apply {
            text = "앱을 길게 누르면 홈에 추가하거나 뺄 수 있어요"
            typeface = fonts.face(500); setTextColor(0x99FFFFFF.toInt()); setTextSize(TypedValue.COMPLEX_UNIT_PX, 28f)
            setPadding(0, 0, 0, 60)
        }
        grid.addView(hint, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.CENTER_HORIZONTAL).apply {
            topMargin = 278 - GRID_TOP + (apps.size + 7) / 8 * 330 - 20
        })
        if (appsOpen && !menu.hasFocus()) grid.getChildAt(focused.coerceIn(0, apps.lastIndex))?.requestFocus()
    }

    private fun togglePin(app: App) {
        val now = pins.filter { id -> apps.any { it.id == id } }
        val remove = app.id in now
        when {
            remove -> pins = now - app.id
            now.size < SHELF_MAX -> pins = now + app.id
            else -> return toast("홈에는 ${SHELF_MAX}개까지 놓을 수 있어요. 먼저 하나를 빼 주세요")
        }
        toast(if (remove) "${app.name}: 홈에서 뺐어요" else "${app.name}: 홈에 추가했어요")
        fillShelf()
    }

    private fun focusGrid() { grid.getChildAt(0)?.requestFocus() }

    private fun openAllApps() {
        appsOpen = true
        allApps.animate().cancel()
        allApps.alpha = 0f
        allApps.visibility = View.VISIBLE
        focusGrid()
        home.descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
        allApps.animate().alpha(1f).setDuration(180).withEndAction(null)
        home.animate().alpha(0f).setDuration(140)
        homeButton.current = false; appsButton.current = true
    }

    /** Shows the home page and focuses one icon of the shelf. */
    private fun goHome(index: Int) {
        home.descendantFocusability = ViewGroup.FOCUS_AFTER_DESCENDANTS
        shelf.getChildAt(index)?.requestFocus()
        if (!appsOpen) return
        appsOpen = false
        homeButton.current = true; appsButton.current = false
        home.animate().alpha(1f).setDuration(180)
        allApps.animate().alpha(0f).setDuration(140).withEndAction { allApps.visibility = View.GONE }
    }

    private fun open(i: Intent) {
        try {
            startActivity(i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
        } catch (e: Exception) { // app removed or disabled, or a system screen this stick does not allow
            android.util.Log.w("SamsungHome", "open failed", e)
            toast("열 수 없어요")
        }
    }

    private fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    private fun readGreetings(): Greetings {
        val o = JSONObject(assets.open("greetings.json").bufferedReader().readText())
        fun lines(a: JSONArray) = List(a.length()) { a.getString(it) }
        val slots = o.getJSONArray("slots")
        val weekend = o.getJSONObject("weekend")
        return Greetings(
            o.getString("name"),
            List(slots.length()) { slots.getJSONObject(it).run { Slot(getInt("from"), lines(getJSONArray("lines"))) } },
            weekend.getInt("from") until weekend.getInt("to"),
            lines(weekend.getJSONArray("lines")),
        )
    }

    private companion object {
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
        const val SHELF_TOP = 736
        const val SHELF_MAX = 9
        const val GRID_TOP = 190
        const val FACE = 192
        val DATE: DateTimeFormatter = DateTimeFormatter.ofPattern("M월 d일 EEEE", Locale.KOREAN)
        val TIME: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm")

        /** Entries that only repeat another app or a page of the settings. */
        val HIDDEN = setOf("com.mitv.dream.settings.MiDreamSettingsActivity", "com.mitv.tvhome.app.TvPlusTrampolineActivity",
            "com.mitv.tvhome.atv.app.TvPlusTrampolineActivity")

        /** Name and picture of the apps drawn for this design, in the order of the all-apps page. */
        val KNOWN = linkedMapOf(
            "com.google.android.youtube.tv" to Look("유튜브", R.drawable.app_youtube),
            "com.netflix.ninja" to Look("넷플릭스", R.drawable.app_netflix),
            "com.spotify.tv.android" to Look("스포티파이", R.drawable.app_spotify),
            "com.coupang.mobile.play" to Look("쿠팡플레이", R.drawable.app_coupang),
            "com.disney.disneyplus" to Look("디즈니+", R.drawable.app_disney),
            "net.cj.em.tving" to Look("티빙", R.drawable.app_tving),
            "kr.co.captv.pooq.tv" to Look("웨이브", R.drawable.app_wavve),
            "com.frograms.wplay" to Look("왓챠", R.drawable.app_watcha),
            "com.amazon.amazonvideo.livingroom" to Look("프라임 비디오", R.drawable.app_prime),
            "com.google.android.youtube.tvmusic" to Look("유튜브 뮤직", R.drawable.app_ytmusic),
            "com.android.vending" to Look("Play 스토어", R.drawable.app_play),
            "com.tcl.browser" to Look("인터넷", R.drawable.app_browser),
            "com.google.android.play.games" to Look("Play 게임", R.drawable.app_games),
            "com.xiaomi.mitv.smartshare" to Look("화면 공유", R.drawable.app_share),
            "com.mitv.tvhome.mitvplus" to Look("Xiaomi TV+", R.drawable.app_miplus),
            "com.mitv.tvhome.atv" to Look("PatchWall", R.drawable.app_patchwall),
        )
    }
}
