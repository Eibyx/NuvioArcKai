package com.nuvio.tv.ui.kai

import android.animation.ValueAnimator
import android.app.Activity
import android.content.Context
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.Build
import android.os.SystemClock
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.ViewGroup
import com.nuvio.tv.R
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * What is seen when the app is opened: the mark of Nuvio spins in, its name comes out of it letter
 * by letter, and the triangle of the mark opens to show the app.
 *
 * It is painted by a thread of its own, on a surface over the window. The app loads underneath at the
 * same time, so opening it does not take longer and the drawing never waits for the loading.
 */
class KaiIntro private constructor(private val activity: Activity) {
    private val view = KaiIntroView(activity) { finish() }
    private var over = false

    /** The app has something to show, so the triangle can open as soon as the logo is complete. */
    fun release() {
        view.ready = true
    }

    /** Any key goes straight to the app. True while the intro is on screen. */
    fun skip(): Boolean {
        if (over) return false
        view.skipped = true
        return true
    }

    private fun finish() {
        if (over) return
        over = true
        (view.parent as? ViewGroup)?.removeView(view)
    }

    companion object {
        /** Null when it is turned off, here or by the system setting that removes the animations. */
        fun start(activity: Activity): KaiIntro? {
            if (!KaiAppearance.intro) return null
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !ValueAnimator.areAnimatorsEnabled()) return null
            return runCatching {
                KaiIntro(activity).also { intro ->
                    activity.addContentView(
                        intro.view,
                        ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    )
                    // Whatever happens with the surface, the app is never left behind it.
                    intro.view.postDelayed({ intro.finish() }, KaiIntroScene.LONGEST_MS + 1_500L)
                }
            }.onFailure { Log.w("KaiIntro", "The intro could not start", it) }.getOrNull()
        }
    }
}

private class KaiIntroView(context: Context, private val onEnd: () -> Unit) :
    SurfaceView(context), SurfaceHolder.Callback, Runnable {

    @Volatile var ready = false
    @Volatile var skipped = false
    @Volatile private var running = false
    private val scene = KaiIntroScene(context.resources)

    init {
        setZOrderOnTop(true)
        holder.setFormat(PixelFormat.TRANSLUCENT)
        holder.addCallback(this)
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        running = true
        Thread(this, "KaiIntro").start()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) = Unit

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        running = false
    }

    override fun run() {
        try {
            scene.load()
            val start = SystemClock.uptimeMillis()
            var opening = -1L
            while (running) {
                val now = SystemClock.uptimeMillis() - start
                if (opening < 0 && scene.mayOpen(now, ready, skipped)) opening = now
                val open = if (opening < 0) 0f else (now - opening) / KaiIntroScene.OPEN_MS.toFloat()
                if (open >= 1f) break
                val surface = holder.surface
                if (!surface.isValid) break
                val canvas = surface.lockHardwareCanvas()
                try {
                    scene.draw(canvas, canvas.width.toFloat(), canvas.height.toFloat(), now, open)
                } finally {
                    surface.unlockCanvasAndPost(canvas)
                }
            }
        } catch (e: Exception) {
            // The surface can go away between two lines when the app is left: then there is nothing to show.
            Log.w("KaiIntro", "The intro stopped: ${e.message}")
        } finally {
            running = false
            post { onEnd() }
        }
    }
}

/** The drawing itself, a function of the time, so any moment of it can be looked at. */
internal class KaiIntroScene(private val resources: Resources) {
    private class Letter(val bitmap: Bitmap, val x: Float)

    private var mark: Bitmap? = null
    private var modern: Bitmap? = null
    private var letters: List<Letter> = emptyList()
    private var sky: Bitmap? = null

    private val picture = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val hole = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR) }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeJoin = Paint.Join.ROUND
        shader = LinearGradient(-0.6f, -1f, 0.9f, 0.8f, intArrayOf(CYAN, VIOLET, PINK), null, Shader.TileMode.CLAMP)
    }
    private val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = RadialGradient(
            0f, 0f, GLOW,
            intArrayOf(Color.argb(150, 0x9A, 0x6B, 0xFF), Color.argb(50, 0x4F, 0xC8, 0xFF), Color.TRANSPARENT),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    private val shine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_ATOP)
        shader = LinearGradient(
            -SHINE, 0f, SHINE, 0f,
            intArrayOf(Color.TRANSPARENT, Color.argb(215, 255, 255, 255), Color.TRANSPARENT), null, Shader.TileMode.CLAMP
        )
    }

    /** The rounded triangle of the mark, one unit from its centre to its corners. */
    private val triangle = Path().apply {
        val corners = listOf(-0.62f to -0.98f, 1.06f to 0f, -0.62f to 0.98f)
        val round = 0.3f
        corners.forEachIndexed { index, (x, y) ->
            val (bx, by) = corners[(index + 2) % 3]
            val (ax, ay) = corners[(index + 1) % 3]
            val before = round / hypot(bx - x, by - y)
            val after = round / hypot(ax - x, ay - y)
            val fromX = x + (bx - x) * before
            val fromY = y + (by - y) * before
            if (index == 0) moveTo(fromX, fromY) else lineTo(fromX, fromY)
            quadTo(x, y, x + (ax - x) * after, y + (ay - y) * after)
        }
        close()
    }

    fun load() {
        fun read(id: Int): Bitmap? =
            BitmapFactory.decodeResource(resources, id, BitmapFactory.Options().apply { inScaled = false })
        mark = read(R.drawable.kai_intro_mark)
        modern = read(R.drawable.kai_intro_modern)
        letters = LETTERS.mapNotNull { (id, x) -> read(id)?.let { Letter(it, x) } }
        sky = paintSky()
    }

    /** Painted once and small: stretched over the screen it costs a single drawing on each frame. */
    private fun paintSky(): Bitmap {
        val bitmap = Bitmap.createBitmap(SKY_WIDTH, SKY_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.rgb(0x0B, 0x0D, 0x1A))
        val paint = Paint()
        listOf(
            Triple(0.12f, 0.04f, Color.rgb(0x1F, 0xB6, 0xE8)),
            Triple(0.93f, 0.94f, Color.rgb(0xC0, 0x43, 0xF0)),
            Triple(0.42f, 1.04f, Color.rgb(0x4A, 0x3D, 0xF0))
        ).forEach { (x, y, colour) ->
            paint.shader = RadialGradient(
                x * SKY_WIDTH, y * SKY_HEIGHT, SKY_WIDTH * 0.52f,
                (colour and 0xFFFFFF) or (0xD0 shl 24), colour and 0xFFFFFF, Shader.TileMode.CLAMP
            )
            canvas.drawPaint(paint)
        }
        return bitmap
    }

    fun mayOpen(ms: Long, ready: Boolean, skipped: Boolean): Boolean =
        skipped || (ready && ms >= COMPLETE_MS) || ms >= LONGEST_MS

    /** [open] goes from 0 to 1 while the triangle shows what is behind. */
    fun draw(canvas: Canvas, width: Float, height: Float, ms: Long, open: Float) {
        // It starts from the colour of the window, so there is no jump.
        canvas.drawColor(Color.rgb(0x0D, 0x0D, 0x0D), PorterDuff.Mode.SRC)
        val unit = min(width / 1920f, height / 1080f)
        canvas.save()
        canvas.translate(width / 2f, height / 2f)
        canvas.scale(unit, unit)
        val halfWidth = width / 2f / unit
        val halfHeight = height / 2f / unit

        sky?.let {
            canvas.save()
            canvas.translate(sin(ms / 1900.0).toFloat() * 70f, cos(ms / 2300.0).toFloat() * 40f)
            canvas.scale(halfWidth * 2.3f / it.width, halfHeight * 2.3f / it.height)
            picture.alpha = (255 * part(ms, 0, 420)).toInt()
            canvas.drawBitmap(it, -it.width / 2f, -it.height / 2f, picture)
            picture.alpha = 255
            canvas.restore()
        }
        dust(canvas, ms, halfWidth, halfHeight)

        // Leaving, the whole logo comes towards you while its triangle opens.
        if (open > 0f) {
            val closer = 1f + 1.5f * easeIn(open)
            canvas.scale(closer, closer, PLAY_X, PLAY_Y)
        }
        logo(canvas, ms)
        if (open > 0f) {
            val size = 46f + (hypot(halfWidth, halfHeight) + 460f) * 1.4f * easeIn(open)
            canvas.translate(PLAY_X, PLAY_Y)
            canvas.scale(size, size)
            canvas.drawPath(triangle, hole)
            line.strokeWidth = 34f / size
            line.alpha = 255
            canvas.drawPath(triangle, line)
        }
        canvas.restore()
    }

    private fun logo(canvas: Canvas, ms: Long) {
        val spin = part(ms, 120, 720)
        if (spin <= 0f) return
        val aside = easeBoth(part(ms, 740, 1_140))
        val x = MARK_X * aside
        val breath = 1f + 0.018f * sin(ms / 380.0).toFloat() * part(ms, 2_100, 2_600)

        glow.alpha = (255 * min(1f, spin * 1.6f) * (1f - 0.35f * aside)).toInt()
        canvas.save()
        canvas.translate(x, 0f)
        canvas.drawCircle(0f, 0f, GLOW, glow)
        // Two outlines of the triangle leave the mark when it lands.
        for (wave in 0..1) {
            val go = part(ms, 470L + wave * 130L, 1_010L + wave * 130L)
            if (go <= 0f || go >= 1f) continue
            val size = 215f + 520f * easeOut(go)
            canvas.save()
            canvas.scale(size, size)
            line.strokeWidth = (15f * (1f - go) + 1f) / size
            line.alpha = (220 * (1f - go)).toInt()
            canvas.drawPath(triangle, line)
            canvas.restore()
        }
        canvas.restore()

        val sweep = part(ms, 1_560, 2_020)
        val shining = sweep > 0f && sweep < 1f
        val layer = if (shining) canvas.saveLayer(-LOGO_WIDTH / 2f, -200f, LOGO_WIDTH / 2f, 200f, null) else -1

        letters.forEachIndexed { index, letter ->
            val start = 860L + index * 75L
            val move = part(ms, start, start + 400)
            if (move <= 0f) return@forEachIndexed
            canvas.save()
            canvas.translate(letter.x - 190f * (1f - back(move, 1.5f)), LETTERS_Y)
            picture.alpha = (255 * min(1f, move * 2.2f)).toInt()
            canvas.drawBitmap(letter.bitmap, -letter.bitmap.width / 2f, -letter.bitmap.height / 2f, picture)
            canvas.restore()
        }
        picture.alpha = 255
        val name = easeOut(part(ms, 1_260, 1_700))
        if (name > 0f) {
            modern?.let {
                canvas.save()
                canvas.translate(MODERN_X, MODERN_Y + 22f * (1f - name))
                canvas.clipRect(-it.width / 2f, -it.height / 2f, it.width * (name - 0.5f), it.height / 2f)
                canvas.drawBitmap(it, -it.width / 2f, -it.height / 2f, picture)
                canvas.restore()
            }
        }
        mark?.let {
            val size = back(spin, 1.6f) * (1.3f - 0.3f * aside) * breath
            canvas.save()
            canvas.translate(x, 0f)
            canvas.rotate(-200f * (1f - easeOut(spin)))
            canvas.scale(size, size)
            canvas.drawBitmap(it, -it.width / 2f, -it.height / 2f, picture)
            canvas.restore()
        }
        if (shining) {
            canvas.save()
            canvas.translate((sweep * 2f - 1f) * (LOGO_WIDTH / 2f + SHINE * 1.4f), 0f)
            canvas.skew(-0.35f, 0f)
            canvas.drawRect(-SHINE, -220f, SHINE, 220f, shine)
            canvas.restore()
            canvas.restoreToCount(layer)
        }
    }

    /** Small lights that float up. */
    private fun dust(canvas: Canvas, ms: Long, halfWidth: Float, halfHeight: Float) {
        val shown = part(ms, 300, 1_100)
        if (shown <= 0f) return
        val tall = halfHeight * 2f + 80f
        for (i in 0 until DUST) {
            val seed = i * 0.6180339f % 1f
            val other = i * 0.4142135f % 1f
            val y = halfHeight + 40f - (other * tall + ms * (0.03f + 0.05f * seed)) % tall
            val x = (seed * 2f - 1f) * halfWidth + sin(ms / 900.0 + i).toFloat() * 26f
            fill.color = when (i % 3) {
                0 -> CYAN
                1 -> PINK
                else -> Color.WHITE
            }
            fill.alpha = (shown * (70 + 90 * (0.5f + 0.5f * sin(ms / 330.0 + i * 1.7).toFloat()))).toInt()
            canvas.drawCircle(x, y, 2.5f + 4.5f * ((i * 0.29f) % 1f), fill)
        }
    }

    private fun part(ms: Long, from: Long, to: Long): Float = ((ms - from).toFloat() / (to - from)).coerceIn(0f, 1f)
    private fun easeOut(t: Float): Float = 1f - (1f - t).pow(3)
    private fun easeIn(t: Float): Float = t * t * (0.25f + 0.75f * t)
    private fun easeBoth(t: Float): Float = if (t < 0.5f) 4f * t * t * t else 1f - (2f - 2f * t).pow(3) / 2f

    /** Goes a little too far and comes back. */
    private fun back(t: Float, strength: Float): Float {
        val u = t - 1f
        return 1f + (strength + 1f) * u * u * u + strength * u * u
    }

    companion object {
        /** When everything is in its place. */
        const val COMPLETE_MS = 2_080L

        /** The triangle opens by then even if the app is still loading: it shows its own progress. */
        const val LONGEST_MS = 5_000L
        const val OPEN_MS = 520L

        private val CYAN = Color.rgb(0x4F, 0xEA, 0xF9)
        private val VIOLET = Color.rgb(0xA0, 0x6B, 0xFF)
        private val PINK = Color.rgb(0xFF, 0x8F, 0xD8)

        // Everything is measured on the drawing of the logo, 1085 x 344, from its middle.
        private const val LOGO_WIDTH = 1085f
        private const val MARK_X = -386f
        private const val PLAY_X = -404f
        private const val PLAY_Y = 5f
        private const val LETTERS_Y = -11.5f
        private const val MODERN_X = 188f
        private const val MODERN_Y = 125f
        private val LETTERS = listOf(
            R.drawable.kai_intro_n to -95f,
            R.drawable.kai_intro_u to 68f,
            R.drawable.kai_intro_v to 228f,
            R.drawable.kai_intro_i to 340.5f,
            R.drawable.kai_intro_o to 462f
        )
        private const val GLOW = 430f
        private const val SHINE = 90f
        private const val DUST = 34
        private const val SKY_WIDTH = 320
        private const val SKY_HEIGHT = 180
    }
}
