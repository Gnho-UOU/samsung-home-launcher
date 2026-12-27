package dev.home.samsungtv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.AssetManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES20.*
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.os.Process
import android.os.SystemClock
import android.service.dreams.DreamService
import android.view.Choreographer
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.time.LocalDateTime
import java.util.concurrent.Executors
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/** The screen saver: a mountain lake in the light and weather of the moment, with the clock behind the mountain. */
class LakeDream : DreamService(), Choreographer.FrameCallback {
    private lateinit var view: GLSurfaceView
    private lateinit var lake: Lake
    private val work = Executors.newSingleThreadExecutor()
    private val weather by lazy { WeatherSource(this) }
    private val fonts by lazy { Fonts(this) }
    private var odd = false
    private val minute = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) = tick()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        isInteractive = false // any button closes it
        isFullscreen = true
        lake = Lake(assets)
        view = GLSurfaceView(this).apply {
            setEGLContextClientVersion(2)
            setEGLConfigChooser(8, 8, 8, 0, 0, 0)
            setRenderer(lake)
            renderMode = GLSurfaceView.RENDERMODE_WHEN_DIRTY
        }
        setContentView(view)
        registerReceiver(minute, IntentFilter(Intent.ACTION_TIME_TICK).apply {
            addAction(Intent.ACTION_TIME_CHANGED); addAction(Intent.ACTION_TIMEZONE_CHANGED)
        })
        tick()
    }

    override fun onDreamingStarted() {
        super.onDreamingStarted()
        Choreographer.getInstance().postFrameCallback(this)
    }

    override fun onDreamingStopped() {
        Choreographer.getInstance().removeFrameCallback(this)
        super.onDreamingStopped()
    }

    override fun onDetachedFromWindow() {
        unregisterReceiver(minute)
        work.shutdown()
        super.onDetachedFromWindow()
    }

    /** The graphics driver keeps the pictures of a closed window: 45 MB. Nothing else runs in this process, so it ends here. */
    override fun onDestroy() {
        super.onDestroy()
        Process.killProcess(Process.myPid())
    }

    /** Every second frame: everything here moves slowly, and 30 a second leaves the stick cool. */
    override fun doFrame(at: Long) {
        odd = !odd
        if (odd) view.requestRender()
        Choreographer.getInstance().postFrameCallback(this)
    }

    private fun tick() {
        show()
        work.execute {
            weather.refresh(System.currentTimeMillis())
            view.post { show() }
        }
    }

    private fun show() {
        val now = LocalDateTime.now()
        val w = weather.cached(System.currentTimeMillis())
        val scene = sceneFor(now.hour * 60 + now.minute, w?.rise ?: 390, w?.set ?: 1110, w?.sky)
        val words = now.format(DATE) + (w?.let { "     ${it.temp}°  ${it.sky.text}".replace('-', '\u2212') } ?: "")
        if (work.isShutdown) return
        work.execute {
            val clock = clock(now.format(TIME), words)
            view.queueEvent { lake.setClock(clock) }
            if (scene != lake.wanted) {
                lake.wanted = scene
                val land = assets.picture("l-$scene"); val sky = assets.picture("s-$scene")
                view.queueEvent { lake.setScene(scene, land, sky) }
            }
        }
    }

    /** The upper half of the screen, as a stencil. */
    private fun clock(time: String, words: String) = Bitmap.createBitmap(1920, 540, Bitmap.Config.ALPHA_8).apply {
        val c = Canvas(this)
        val big = textPaint(fonts, 500, 342f, Color.WHITE, -.04f)
        c.drawText(time, 936f - (big.measureText(time) - 13.7f) / 2, 428f, big)
        val small = textPaint(fonts, 500, 36f, Color.WHITE, 0f)
        c.drawText(words, 936f - small.measureText(words) / 2, 134f, small)
    }
}

private fun AssetManager.picture(name: String): Bitmap = open("lake/$name.webp").use {
    BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inPremultiplied = false })!!
}

private fun AssetManager.text(name: String) = open("lake/$name").bufferedReader().use { it.readText() }

/** Draws the baked layers (design/lake.html) with lake.frag, and snow or rain over them. Lives on the GL thread. */
private class Lake(private val assets: AssetManager) : GLSurfaceView.Renderer {
    private class Scene(val name: String, val land: Int, val sky: Int) {
        val night = name == "night"
        val rain = name.startsWith("rain")
        val falls = rain || name.startsWith("snow")
        val dark = name.endsWith("n")
        val mist = if (falls || name.startsWith("cloud")) .75f else if (name == "dusk") .3f else .5f
    }

    @Volatile var wanted: String? = null // used by the loading thread only
    private var scene: Scene? = null
    private var before: Scene? = null
    private var changed = 0L
    private var opened = 0L
    private var clock = 0
    private var fixed = IntArray(0) // mask, stars, noise, moon
    private var program = 0
    private var fall = 0
    private val screen = floats(-1f, -1f, 3f, -1f, -1f, 3f)
    private val drops = drops()

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = program("lake"); fall = program("fall")
        fixed = intArrayOf(
            texture(assets.picture("mask")), texture(assets.picture("stars")),
            texture(assets.picture("noise"), repeat = true), texture(moon(assets.picture("moon"), moonAge(System.currentTimeMillis()))),
        )
        glUseProgram(program)
        listOf("land", "mask", "sky", "stars", "noise", "clock", "moon").forEachIndexed { i, n -> glUniform1i(glGetUniformLocation(program, n), i) }
        glClearColor(0f, 0f, 0f, 1f)
        glBlendFunc(GL_SRC_ALPHA, GL_ONE_MINUS_SRC_ALPHA)
        opened = SystemClock.uptimeMillis()
    }

    override fun onSurfaceChanged(gl: GL10?, w: Int, h: Int) = glViewport(0, 0, w, h)

    fun setClock(b: Bitmap) {
        if (clock != 0) glDeleteTextures(1, intArrayOf(clock), 0)
        clock = texture(b)
    }

    fun setScene(name: String, land: Bitmap, sky: Bitmap) {
        drop(before)
        before = scene
        scene = Scene(name, texture(land), texture(sky))
        changed = SystemClock.uptimeMillis()
    }

    private fun drop(s: Scene?) { if (s != null) glDeleteTextures(2, intArrayOf(s.land, s.sky), 0) }

    override fun onDrawFrame(gl: GL10?) {
        glClear(GL_COLOR_BUFFER_BIT)
        val s = scene ?: return
        val now = SystemClock.uptimeMillis()
        val t = (now - opened) % 600_000 / 1000f // lake.frag and fall.vert repeat after 600 s
        val fade = ((now - changed) / if (before == null) 1500f else 4000f).coerceIn(0f, 1f).let { it * it * (3 - 2 * it) }
        before?.let { draw(it, t, 1f); if (fade < 1f) return@let; drop(it); before = null }
        draw(s, t, fade)
    }

    private fun draw(s: Scene, t: Float, alpha: Float) {
        if (alpha < 1f) glEnable(GL_BLEND) else glDisable(GL_BLEND)
        glUseProgram(program)
        intArrayOf(s.land, fixed[0], s.sky, fixed[1], fixed[2], clock, fixed[3]).forEachIndexed { i, id ->
            glActiveTexture(GL_TEXTURE0 + i); glBindTexture(GL_TEXTURE_2D, id)
        }
        set(program, "T", t); set(program, "night", if (s.night) 1f else 0f); set(program, "mist", s.mist); set(program, "alpha", alpha)
        val a = glGetAttribLocation(program, "a")
        glEnableVertexAttribArray(a)
        glVertexAttribPointer(a, 2, GL_FLOAT, false, 0, screen)
        glDrawArrays(GL_TRIANGLES, 0, 3)
        glDisableVertexAttribArray(a)
        if (!s.falls) return

        glEnable(GL_BLEND)
        glUseProgram(fall)
        set(fall, "T", t); set(fall, "rain", if (s.rain) 1f else 0f); set(fall, "alpha", alpha); set(fall, "dim", if (s.dark) .62f else 1f)
        val seed = glGetAttribLocation(fall, "seed"); val corner = glGetAttribLocation(fall, "corner")
        glEnableVertexAttribArray(seed); glEnableVertexAttribArray(corner)
        drops.position(0); glVertexAttribPointer(seed, 4, GL_FLOAT, false, 24, drops)
        drops.position(4); glVertexAttribPointer(corner, 2, GL_FLOAT, false, 24, drops)
        glDrawArrays(GL_TRIANGLES, 0, DROPS * 6)
        glDisableVertexAttribArray(seed); glDisableVertexAttribArray(corner)
    }

    private fun set(p: Int, name: String, v: Float) = glUniform1f(glGetUniformLocation(p, name), v)

    private fun program(name: String): Int {
        val p = glCreateProgram()
        for ((type, end) in listOf(GL_VERTEX_SHADER to "vert", GL_FRAGMENT_SHADER to "frag")) {
            val s = glCreateShader(type)
            glShaderSource(s, assets.text("$name.$end")); glCompileShader(s); glAttachShader(p, s)
        }
        glLinkProgram(p)
        val ok = IntArray(1)
        glGetProgramiv(p, GL_LINK_STATUS, ok, 0)
        if (ok[0] == 0) android.util.Log.e("SamsungHome", "$name: ${glGetProgramInfoLog(p)}")
        return p
    }

    private fun texture(b: Bitmap, repeat: Boolean = false): Int {
        val id = IntArray(1)
        glGenTextures(1, id, 0)
        glBindTexture(GL_TEXTURE_2D, id[0])
        GLUtils.texImage2D(GL_TEXTURE_2D, 0, b, 0)
        if (repeat) glGenerateMipmap(GL_TEXTURE_2D)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, if (repeat) GL_LINEAR_MIPMAP_LINEAR else GL_LINEAR)
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR)
        val wrap = if (repeat) GL_REPEAT else GL_CLAMP_TO_EDGE
        glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, wrap); glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, wrap)
        b.recycle()
        return id[0]
    }

    /** Tonight's moon: the full one, with its dark part left faint. [age] is 0 at new moon and .5 at full moon. */
    private fun moon(full: Bitmap, age: Double): Bitmap {
        val n = full.width
        val px = IntArray(n * n)
        full.getPixels(px, 0, n, 0, 0, n, n)
        val side = sin(2 * PI * age); val front = -cos(2 * PI * age)
        for (i in px.indices) {
            val x = (i % n + .5) / n * 2.05 - 1.025; val y = (i / n + .5) / n * 2.05 - 1.025
            val r = x * x + y * y
            val lit = if (r >= 1) 0.0 else (x * .94 - y * .34) * side + sqrt(1 - r) * front // leaning a little
            val a = (.14 + .86 * ((lit + .04) / .30).coerceIn(0.0, 1.0)) * ((1 - sqrt(r)) * n / 2).coerceIn(0.0, 1.0)
            px[i] = (px[i] and 0xFFFFFF) or ((a * 255).toInt() shl 24)
        }
        full.recycle()
        // Drawn on a canvas to get colours multiplied by alpha, as lake.frag expects.
        return Bitmap.createBitmap(n, n, Bitmap.Config.ARGB_8888).also { Canvas(it).drawBitmap(px, 0, n, 0f, 0f, n, n, true, Paint()) }
    }

    private companion object {
        const val DROPS = 420

        fun floats(vararg v: Float): FloatBuffer =
            ByteBuffer.allocateDirect(v.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(v); position(0) }

        /** Two triangles for each flake or drop, all with the same four random numbers. */
        fun drops(): FloatBuffer {
            val corners = floatArrayOf(-1f, -1f, 1f, -1f, -1f, 1f, -1f, 1f, 1f, -1f, 1f, 1f)
            val r = Random(7)
            return floats(*FloatArray(DROPS * 36).also { v ->
                for (d in 0 until DROPS) {
                    val seed = FloatArray(4) { r.nextFloat() }
                    for (k in 0 until 6) {
                        seed.copyInto(v, (d * 6 + k) * 6)
                        corners.copyInto(v, (d * 6 + k) * 6 + 4, k * 2, k * 2 + 2)
                    }
                }
            })
        }
    }
}
