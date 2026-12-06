package com.kakashi.jarvis
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.view.View
import android.view.animation.LinearInterpolator

class ReactorView(c: Context) : View(c) {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; color = Color.parseColor("#4FE3FF") }
    private var a = 0f
    private val an = ValueAnimator.ofFloat(0f, 360f).apply {
        duration = 5000; repeatCount = -1; interpolator = LinearInterpolator()
        addUpdateListener { a = it.animatedValue as Float; invalidate() }
    }
    init { setLayerType(LAYER_TYPE_SOFTWARE, null) }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); an.start() }
    override fun onDetachedFromWindow() { an.cancel(); super.onDetachedFromWindow() }
    override fun onDraw(c: Canvas) {
        val cx = width / 2f; val cy = height / 2f; val r = minOf(cx, cy) * 0.92f
        p.setShadowLayer(r * 0.06f, 0f, 0f, p.color)
        p.alpha = 255; p.strokeWidth = r * 0.03f
        c.drawCircle(cx, cy, r, p)
        c.save(); c.rotate(a, cx, cy)
        for (i in 0 until 60) { c.drawLine(cx, cy - r * 0.93f, cx, cy - r * 0.86f, p); c.rotate(6f, cx, cy) }
        c.restore()
        c.save(); c.rotate(-a * 1.5f, cx, cy)
        p.strokeWidth = r * 0.12f; p.alpha = 150
        val o = RectF(cx - r * 0.7f, cy - r * 0.7f, cx + r * 0.7f, cy + r * 0.7f)
        for (i in 0 until 3) c.drawArc(o, i * 120f, 85f, false, p)
        c.restore()
        p.alpha = 255; p.strokeWidth = r * 0.04f
        c.drawCircle(cx, cy, r * 0.5f, p)
        p.color = Color.parseColor("#FFC83D"); c.save(); c.rotate(a * 2, cx, cy)
        c.drawArc(RectF(cx - r * 0.58f, cy - r * 0.58f, cx + r * 0.58f, cy + r * 0.58f), 0f, 50f, false, p)
        c.restore(); p.color = Color.parseColor("#4FE3FF")
    }
}
