package com.kakashi.jarvis
import android.animation.*
import android.content.Context
import android.graphics.*
import android.net.Uri
import android.view.*
import android.view.animation.LinearInterpolator
import android.widget.*
import java.io.File

object Logo {
    fun file(c: Context) = File(c.filesDir, "logo.png")
    fun bitmap(c: Context): Bitmap? = try { if (file(c).exists()) BitmapFactory.decodeFile(file(c).path) else null } catch (e: Exception) { null }
    fun save(c: Context, uri: Uri): Boolean {
        return try {
            val src = c.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) } ?: return false
            val k = 256f / maxOf(src.width, src.height)
            val bm = if (k < 1f) Bitmap.createScaledBitmap(src, (src.width * k).toInt(), (src.height * k).toInt(), true) else src
            file(c).outputStream().use { bm.compress(Bitmap.CompressFormat.PNG, 100, it) }
            true
        } catch (e: Exception) { false }
    }
}

object Fx {
    /** Small floating badge: reactor ring + the user's own logo (if uploaded) with a soft pulse. */
    fun badge(c: Context, px: Int): View {
        val f = FrameLayout(c)
        f.addView(ReactorView(c), FrameLayout.LayoutParams(px, px))
        val bm = Logo.bitmap(c)
        if (bm != null) {
            val iv = ImageView(c); iv.setImageBitmap(bm); iv.scaleType = ImageView.ScaleType.CENTER_CROP
            val s = (px * 0.56f).toInt()
            f.addView(iv, FrameLayout.LayoutParams(s, s, Gravity.CENTER))
            val an = ObjectAnimator.ofFloat(iv, "alpha", 0.65f, 1f).apply { duration = 900; repeatCount = ValueAnimator.INFINITE; repeatMode = ValueAnimator.REVERSE }
            f.addOnAttachStateChangeListener(object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) { an.start() }
                override fun onViewDetachedFromWindow(v: View) { an.cancel() }
            })
        }
        return f
    }
}

/** Animated dark HUD background: faint grid, drifting particles, slow scan line. */
class HudBackground(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val rnd = java.util.Random(7)
    private val n = 36
    private val px = FloatArray(n) { rnd.nextFloat() }
    private val py = FloatArray(n) { rnd.nextFloat() }
    private val sp = IntArray(n) { 1 + rnd.nextInt(3) }
    private val pr = FloatArray(n) { 1.2f + rnd.nextFloat() * 2.2f }
    private var ph = 0f
    private val an = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 12000; repeatCount = ValueAnimator.INFINITE; interpolator = LinearInterpolator()
        addUpdateListener { ph = it.animatedValue as Float; invalidate() }
    }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); an.start() }
    override fun onDetachedFromWindow() { an.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(c: Canvas) {
        val w = width.toFloat(); val h = height.toFloat()
        c.drawColor(Color.parseColor("#05080C"))
        p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = Color.parseColor("#4FE3FF"); p.alpha = 14
        val g = resources.displayMetrics.density * 48f
        var x = 0f; while (x < w) { c.drawLine(x, 0f, x, h, p); x += g }
        var y = 0f; while (y < h) { c.drawLine(0f, y, w, y, p); y += g }
        p.alpha = 45; p.strokeWidth = 2f
        val sy = ph * h; c.drawLine(0f, sy, w, sy, p)
        p.style = Paint.Style.FILL; p.alpha = 90
        for (i in 0 until n) {
            val yy = (((py[i] - ph * sp[i]) % 1f) + 1f) % 1f
            c.drawCircle(px[i] * w, yy * h, pr[i], p)
        }
    }
}

/** Full-screen Iron-Man style boot intro: HUD rings, helmet scan-in, glowing eyes, boot text. Tap to skip. */
class IntroView(c: Context, private val onDone: () -> Unit) : View(c) {
    private val cy = Color.parseColor("#4FE3FF")
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.MONOSPACE; textAlign = Paint.Align.CENTER }
    private var t = 0f
    private var finished = false
    private val shell = Path(); private val face = Path(); private val eyeL = Path(); private val eyeR = Path()
    private var cx = 0f; private var cyy = 0f; private var u = 0f
    private var shellSh: Shader? = null; private var faceSh: Shader? = null; private var glowSh: Shader? = null
    private val lines = listOf("INITIALIZING CORE SYSTEMS...", "VOICE MODULE ........ ONLINE", "AI LINK .............. READY", "WELCOME BACK, BOSS")

    private val anim = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 5200; interpolator = LinearInterpolator()
        addUpdateListener { t = it.animatedValue as Float; invalidate() }
        addListener(object : AnimatorListenerAdapter() { override fun onAnimationEnd(a: Animator) { finish() } })
    }
    private fun finish() { if (!finished) { finished = true; onDone() } }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); anim.start() }
    override fun onDetachedFromWindow() { anim.removeAllListeners(); anim.cancel(); super.onDetachedFromWindow() }
    override fun onTouchEvent(e: MotionEvent): Boolean { if (e.action == MotionEvent.ACTION_DOWN) anim.cancel(); return true }

    private fun X(x: Float) = cx + x * u
    private fun Y(y: Float) = cyy + y * u * 1.1f
    private fun seg(v: Float, a: Float, b: Float) = ((v - a) / (b - a)).coerceIn(0f, 1f)
    private fun ease(x: Float) = x * x * (3f - 2f * x)

    override fun onSizeChanged(w: Int, h: Int, ow: Int, oh: Int) {
        cx = w / 2f; cyy = h * 0.38f; u = minOf(w * 0.34f, h * 0.2f)
        shell.reset()
        shell.moveTo(X(0f), Y(-1f))
        shell.cubicTo(X(.45f), Y(-1f), X(.72f), Y(-.72f), X(.74f), Y(-.30f))
        shell.cubicTo(X(.76f), Y(.10f), X(.66f), Y(.45f), X(.50f), Y(.72f))
        shell.cubicTo(X(.38f), Y(.92f), X(.22f), Y(1.02f), X(0f), Y(1.04f))
        shell.cubicTo(X(-.22f), Y(1.02f), X(-.38f), Y(.92f), X(-.50f), Y(.72f))
        shell.cubicTo(X(-.66f), Y(.45f), X(-.76f), Y(.10f), X(-.74f), Y(-.30f))
        shell.cubicTo(X(-.72f), Y(-.72f), X(-.45f), Y(-1f), X(0f), Y(-1f))
        shell.close()
        face.reset()
        face.moveTo(X(0f), Y(-.62f))
        face.cubicTo(X(.30f), Y(-.62f), X(.56f), Y(-.50f), X(.60f), Y(-.22f))
        face.cubicTo(X(.63f), Y(.08f), X(.52f), Y(.44f), X(.38f), Y(.68f))
        face.cubicTo(X(.28f), Y(.84f), X(.14f), Y(.92f), X(0f), Y(.94f))
        face.cubicTo(X(-.14f), Y(.92f), X(-.28f), Y(.84f), X(-.38f), Y(.68f))
        face.cubicTo(X(-.52f), Y(.44f), X(-.63f), Y(.08f), X(-.60f), Y(-.22f))
        face.cubicTo(X(-.56f), Y(-.50f), X(-.30f), Y(-.62f), X(0f), Y(-.62f))
        face.close()
        eyeR.reset(); eyeR.moveTo(X(.10f), Y(-.20f)); eyeR.lineTo(X(.50f), Y(-.28f)); eyeR.lineTo(X(.52f), Y(-.14f)); eyeR.lineTo(X(.14f), Y(-.06f)); eyeR.close()
        eyeL.reset(); eyeL.moveTo(X(-.10f), Y(-.20f)); eyeL.lineTo(X(-.50f), Y(-.28f)); eyeL.lineTo(X(-.52f), Y(-.14f)); eyeL.lineTo(X(-.14f), Y(-.06f)); eyeL.close()
        shellSh = LinearGradient(0f, Y(-1f), 0f, Y(1.04f), Color.parseColor("#C3141F"), Color.parseColor("#5C0710"), Shader.TileMode.CLAMP)
        faceSh = LinearGradient(0f, Y(-.62f), 0f, Y(.94f), Color.parseColor("#FFD866"), Color.parseColor("#A87414"), Shader.TileMode.CLAMP)
        glowSh = RadialGradient(cx, cyy, u * 2.1f, Color.argb(90, 79, 227, 255), Color.TRANSPARENT, Shader.TileMode.CLAMP)
    }

    override fun onDraw(c: Canvas) {
        if (u <= 0f) return
        val w = width.toFloat(); val h = height.toFloat()
        c.drawColor(Color.BLACK)
        // grid
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 1f; p.color = cy
        p.alpha = (ease(seg(t, 0f, .25f)) * 38).toInt()
        var gx = 0f; while (gx < w) { c.drawLine(gx, 0f, gx, h, p); gx += w / 10f }
        var gy = 0f; while (gy < h) { c.drawLine(0f, gy, w, gy, p); gy += w / 10f }
        // glow
        p.style = Paint.Style.FILL; p.shader = glowSh; p.alpha = (ease(seg(t, 0f, .4f)) * 255).toInt()
        c.drawCircle(cx, cyy, u * 2.1f, p); p.shader = null
        // rings
        val ra = ease(seg(t, 0f, .3f))
        p.style = Paint.Style.STROKE; p.color = cy
        p.strokeWidth = 2f; p.alpha = (160 * ra).toInt(); c.drawCircle(cx, cyy, u * 1.45f * ra, p)
        c.save(); c.rotate(t * 540f, cx, cyy)
        p.strokeWidth = 5f; p.alpha = (210 * ra).toInt()
        val o = RectF(cx - u * 1.58f, cyy - u * 1.58f, cx + u * 1.58f, cyy + u * 1.58f)
        for (i in 0 until 4) c.drawArc(o, i * 90f, 52f, false, p)
        c.restore()
        c.save(); c.rotate(-t * 360f, cx, cyy)
        p.strokeWidth = 2f; p.alpha = (140 * ra).toInt()
        for (i in 0 until 72) { c.drawLine(cx, cyy - u * 1.72f, cx, cyy - u * 1.80f, p); c.rotate(5f, cx, cyy) }
        c.restore()
        // helmet scan-in
        val rv = ease(seg(t, .12f, .55f))
        if (rv > 0f) {
            val top = Y(-1.06f); val bot = Y(1.1f); val edge = top + (bot - top) * rv
            c.save(); c.clipRect(0f, top, w, edge)
            p.style = Paint.Style.FILL; p.alpha = 255; p.shader = shellSh; c.drawPath(shell, p)
            p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = u * 0.03f; p.color = Color.parseColor("#2A0408"); c.drawPath(shell, p)
            p.style = Paint.Style.FILL; p.shader = faceSh; c.drawPath(face, p)
            p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = u * 0.025f; p.color = Color.parseColor("#5A3A05"); c.drawPath(face, p)
            p.strokeWidth = u * 0.018f
            c.drawLine(X(0f), Y(-.62f), X(0f), Y(-.30f), p)
            c.drawLine(X(0f), Y(-.04f), X(0f), Y(.42f), p)
            c.drawLine(X(-.12f), Y(.55f), X(.12f), Y(.55f), p)
            c.drawLine(X(-.09f), Y(.63f), X(.09f), Y(.63f), p)
            c.drawLine(X(-.06f), Y(.71f), X(.06f), Y(.71f), p)
            c.drawLine(X(-.42f), Y(.22f), X(-.30f), Y(.62f), p)
            c.drawLine(X(.42f), Y(.22f), X(.30f), Y(.62f), p)
            // eyes power on
            val eo = seg(t, .52f, .66f)
            val open = if (eo <= 0f) 0f else if (eo < 1f) (if (((eo * 12f).toInt()) % 2 == 0) 1f else 0.25f) else 1f
            if (open > 0f) {
                c.save(); c.scale(1f, open, cx, Y(-.17f))
                p.style = Paint.Style.STROKE; p.color = cy
                for (k in 3 downTo 1) { p.strokeWidth = u * (0.02f + 0.035f * k); p.alpha = 38; c.drawPath(eyeL, p); c.drawPath(eyeR, p) }
                p.style = Paint.Style.FILL; p.color = Color.WHITE; p.alpha = 255; c.drawPath(eyeL, p); c.drawPath(eyeR, p)
                c.restore()
            }
            c.restore()
            if (rv < 1f) { p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 3f; p.color = cy; p.alpha = 230; c.drawLine(cx - u * .9f, edge, cx + u * .9f, edge, p) }
        }
        // title + boot lines
        val ta = seg(t, .55f, .7f)
        if (ta > 0f) {
            tp.color = cy; tp.alpha = (255 * ta).toInt(); tp.isFakeBoldText = true
            tp.textSize = u * 0.30f; tp.letterSpacing = 0.25f; tp.setShadowLayer(16f, 0f, 0f, cy)
            val ty = Y(1.04f) + u * 0.55f
            c.drawText("J.A.R.V.I.S", cx, ty, tp)
            tp.clearShadowLayer(); tp.isFakeBoldText = false; tp.letterSpacing = 0.05f; tp.textSize = u * 0.105f
            for (i in lines.indices) {
                val pr = seg(t, .66f + i * .06f, .72f + i * .06f)
                if (pr <= 0f) continue
                val s = lines[i]; val k = (s.length * pr).toInt()
                tp.color = if (i == lines.size - 1) Color.parseColor("#FFC83D") else cy
                tp.alpha = 220
                c.drawText(s.substring(0, k), cx, ty + u * 0.28f * (i + 1), tp)
            }
        }
        // progress bar + skip hint
        val by = h * 0.93f; val bw = w * 0.6f
        p.shader = null; p.style = Paint.Style.STROKE; p.strokeWidth = 2f; p.color = cy; p.alpha = 120
        c.drawRect(cx - bw / 2, by, cx + bw / 2, by + 10f, p)
        p.style = Paint.Style.FILL; p.alpha = 230; c.drawRect(cx - bw / 2, by, cx - bw / 2 + bw * t, by + 10f, p)
        tp.color = Color.LTGRAY; tp.alpha = 90; tp.textSize = u * 0.08f; tp.letterSpacing = 0.1f
        c.drawText("TAP TO SKIP", cx, by + 40f, tp)
    }
}
