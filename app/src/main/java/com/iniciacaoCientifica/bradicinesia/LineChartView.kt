package com.iniciacaoCientifica.bradicinesia

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import kotlin.math.max

class LineChartView @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null
) : View(ctx, attrs) {

    private val paintAxis = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.DKGRAY
        strokeWidth = 2f
    }
    private val paintLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        strokeWidth = 3f
    }
    private var t: List<Double> = emptyList()
    private var y: List<Double> = emptyList()

    fun setData(samples: List<PinchTestView.Sample>) {
        if (samples.isEmpty()) { t = emptyList(); y = emptyList(); invalidate(); return }
        val t0 = samples.first().tMs.toDouble() / 1000.0
        t = samples.map { it.tMs.toDouble() / 1000.0 - t0 }
        y = samples.map { it.dPx.toDouble() }
        invalidate()
    }

    override fun onDraw(c: Canvas) {
        super.onDraw(c)
        c.drawColor(Color.BLACK)
        val w = width.toFloat()
        val h = height.toFloat()
        c.drawLine(0f, h-1f, w, h-1f, paintAxis)
        c.drawLine(1f, 0f, 1f, h, paintAxis)

        if (t.isEmpty()) return

        val tMax = t.last()
        val yMin = y.minOrNull() ?: 0.0
        val yMax = y.maxOrNull() ?: 1.0
        val ySpan = max(1e-6, yMax - yMin)

        var xPrev = 0f
        var yPrev = (h - ((y[0]-yMin)/ySpan) * (h-4f) - 2f).toFloat()

        val n = t.size
        for (i in 1 until n) {
            val x = (t[i] / max(1e-6, tMax)) * (w-4f) + 2f
            val yy = (h - ((y[i]-yMin)/ySpan) * (h-4f) - 2f)
            c.drawLine(xPrev, yPrev, x.toFloat(), yy.toFloat(), paintLine)
            xPrev = x.toFloat(); yPrev = yy.toFloat()
        }
    }
}