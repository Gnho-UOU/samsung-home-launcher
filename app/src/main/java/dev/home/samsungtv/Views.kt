package dev.home.samsungtv

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.graphics.drawable.Drawable
import android.text.TextPaint
import android.text.TextUtils
import android.view.View
import android.view.ViewGroup
import android.view.animation.PathInterpolator

// All sizes are pixels of the 1920x1080 design in mockup-samsung/home2.html.

const val INK = 0xFFFFFFFF.toInt()
const val SOFT = 0xCCFFFFFF.toInt()
const val PAPER = 0xFFF4F7FB.toInt()
const val DARK = 0xFF0E1726.toInt()
const val BLUE = 0xFF1A6DFF.toInt()
val EASE = PathInterpolator(.22f, .8f, .24f, 1f)

private const val FILTERED = Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG

/** SUIT, one variable font for Korean, Latin and digits. */
class Fonts(private val c: Context) {
    private val made = HashMap<Int, Typeface>()

    @Synchronized
    fun face(weight: Int): Typeface = made.getOrPut(weight) {
        val font = Font.Builder(c.resources, R.font.suit).setFontVariationSettings("'wght' $weight").build()
        Typeface.CustomFallbackBuilder(FontFamily.Builder(font).build()).build()
    }
}

fun textPaint(fonts: Fonts, weight: Int, size: Float, color: Int, spacing: Float = -.01f) = TextPaint(FILTERED).apply {
    typeface = fonts.face(weight); textSize = size; this.color = color; letterSpacing = spacing
}

/** The rounded square of the app icons, [size] wide with its corner at 0,0. */
fun squircle(size: Float) = Path().apply {
    val k = .14f * size; val m = .5f * size; val f = .86f * size
    moveTo(m, 0f)
    cubicTo(f, 0f, size, k, size, m); cubicTo(size, f, f, size, m, size)
    cubicTo(k, size, 0f, f, 0f, m); cubicTo(0f, k, k, 0f, m, 0f)
    close()
}

/** A view whose look moves between resting (0) and focused (1). */
abstract class FocusView(c: Context) : View(c) {
    protected var focus = 0f
    private var animator: ValueAnimator? = null

    init {
        isFocusable = true
        isClickable = true
        defaultFocusHighlightEnabled = false
    }

    override fun onFocusChanged(gain: Boolean, direction: Int, previous: Rect?) {
        super.onFocusChanged(gain, direction, previous)
        animator?.cancel()
        animator = ValueAnimator.ofFloat(focus, if (gain) 1f else 0f).apply {
            duration = 170
            interpolator = EASE
            addUpdateListener { focus = it.animatedValue as Float; invalidate() }
            start()
        }
    }
}

/** One app icon with its name. The view is larger than the icon, to leave room for the ring and the name. */
class IconView(c: Context, private val size: Int, fonts: Fonts, private val face: Bitmap, private val name: String) : FocusView(c) {
    private val facePaint = Paint(FILTERED)
    private val ringSize = size * GROW + 16.5f
    private val ringPath = squircle(ringSize)
    private val ring = Paint(FILTERED).apply { style = Paint.Style.STROKE; strokeWidth = 5.5f; color = INK }
    private val rest = textPaint(fonts, 600, 27f, SOFT)
    private val bold = textPaint(fonts, 700, 27f, INK)
    private val restName = fit(rest)
    private val boldName = fit(bold)

    init { contentDescription = name }

    private fun fit(p: TextPaint) = TextUtils.ellipsize(name, p, size + 26f, TextUtils.TruncateAt.END).toString()

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(size + 2 * PAD, size + 2 * PAD + 30)

    override fun onDraw(c: Canvas) {
        val mid = PAD + size / 2f
        val half = size / 2f * (1f + (GROW - 1f) * focus)
        if (focus > 0f) {
            ring.alpha = (focus * 255).toInt()
            c.save(); c.translate(mid - ringSize / 2, mid - ringSize / 2); c.drawPath(ringPath, ring); c.restore()
        }
        c.drawBitmap(face, null, RectF(mid - half, mid - half, mid + half, mid + half), facePaint)
        val on = focus > .5f
        val text = if (on) boldName else restName
        val paint = if (on) bold else rest
        c.drawText(text, mid - paint.measureText(text) / 2, PAD + size + NAME, paint)
    }

    companion object {
        const val PAD = 40
        const val GROW = 1.11f
        private const val NAME = 48f
    }
}

/** One button of the top menu. It shows its name below while it is focused. */
class MenuButton(
    c: Context, fonts: Fonts, private val label: String, icon: Drawable, filled: Drawable?, private val restWidth: Int,
) : FocusView(c) {
    var current = false // the page on screen
        set(v) { if (field != v) { field = v; requestLayout(); invalidate() } }
    var faded = false
        set(v) { if (field != v) { field = v; invalidate() } }

    private val white = icon.sized(INK)
    private val dark = icon.constantState!!.newDrawable().sized(DARK)
    private val blue = filled?.sized(BLUE)
    private val fill = Paint(FILTERED)
    private val text = textPaint(fonts, 700, 28f, INK).apply { textAlign = Paint.Align.CENTER }

    init { contentDescription = label }

    private fun Drawable.sized(color: Int) = mutate().apply { setTint(color); setBounds(0, 0, 38, 38) }

    override fun onMeasure(w: Int, h: Int) = setMeasuredDimension(if (current) 112 else restWidth, 67)

    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        val lit = current && !(parent.parent as ViewGroup).hasFocus() // the menu itself is not in use
        if (current) {
            fill.color = if (lit) PAPER else 0x2EFFFFFF
            c.drawRoundRect(0f, 0f, w, h, h / 2, h / 2, fill)
        }
        if (focus > 0f) {
            fill.color = PAPER; fill.alpha = (focus * 255).toInt()
            c.drawRoundRect(0f, 0f, w, h, h / 2, h / 2, fill)
            text.alpha = fill.alpha
            c.drawText(label, w / 2, 119f, text)
        }
        val icon = if (focus > .5f) dark else if (lit && blue != null) blue else white
        icon.alpha = if (faded) 100 else 255
        c.translate((w - 38) / 2, (h - 38) / 2)
        icon.draw(c)
    }
}

/** Clock, greeting and date. */
class LeadView(c: Context, fonts: Fonts) : View(c) {
    var time = ""
    var greeting = ""
    var date = ""

    private val clock = textPaint(fonts, 700, 216f, INK, -.035f)
    private val hello = textPaint(fonts, 600, 44f, INK)
    private val day = textPaint(fonts, 500, 32f, 0xC7FFFFFF.toInt())

    fun refresh() { contentDescription = "$time. $greeting. $date"; invalidate() }

    override fun onDraw(c: Canvas) {
        c.translate(0f, -TOP.toFloat())
        c.drawText(time, 85f, 454f, clock)
        c.drawText(greeting, 90f, 552f, hello)
        c.drawText(date, 90f, 605f, day)
    }

    companion object { const val TOP = 250 } // where the view starts on the screen
}

/** Logo on the left, weather on the right. */
class CornersView(c: Context, fonts: Fonts, private val logo: Drawable) : View(c) {
    private var temp = ""
    private var icon: Drawable? = null
    private val paint = textPaint(fonts, 600, 32f, INK)

    fun show(w: Weather?, sky: Drawable?) {
        temp = w?.let { "${it.temp}°".replace('-', '\u2212') } ?: ""
        icon = sky
        contentDescription = w?.let { "${it.sky.text}, $temp" }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        logo.setBounds(80, 66, 263, 94); logo.draw(c)
        val sky = icon ?: return
        val x = width - 80 - paint.measureText(temp)
        c.drawText(temp, x, 88f, paint)
        sky.setBounds(x.toInt() - 54, 56, x.toInt() - 14, 96); sky.draw(c)
    }
}
