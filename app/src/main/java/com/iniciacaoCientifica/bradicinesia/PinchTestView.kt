package com.iniciacaoCientifica.bradicinesia

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.View
import java.io.Serializable
import kotlin.math.hypot

class PinchTestView @JvmOverloads constructor(
    ctx: Context, attrs: AttributeSet? = null
) : View(ctx, attrs) {

    data class Sample(val tMs: Long, val dPx: Float) : Serializable

    private val samples = mutableListOf<Sample>()

    private var startT = 0L
    private var active = false

    private var x0 = -1f; private var y0 = -1f
    private var x1 = -1f; private var y1 = -1f
    private var currentD = 0f

    private val paintPt = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL; color = Color.WHITE
    }
    private val paintLine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 4f; color = Color.LTGRAY
    }
    private val paintText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE; textSize = 34f
    }

    var onTrialFinished: ((List<Sample>) -> Unit)? = null

    fun reset() {
        samples.clear()
        active = false
        currentD = 0f
        invalidate()
    }

    override fun onTouchEvent(ev: MotionEvent): Boolean {
        when (ev.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                if (ev.pointerCount >= 2 && !active) {
                    startT = SystemClock.elapsedRealtime()
                    samples.clear()
                    active = true
                    updatePointers(ev)
                } else {
                    updatePointers(ev)
                }
            }
            MotionEvent.ACTION_MOVE -> {
                if (ev.pointerCount >= 2) {
                    updatePointers(ev)
                    val t = SystemClock.elapsedRealtime() - startT
                    samples.add(Sample(t, currentD))
                    invalidate()
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP, MotionEvent.ACTION_CANCEL -> {
                if (active && ev.pointerCount <= 2) {
                    active = false
                    onTrialFinished?.invoke(samples.toList())
                }
                updatePointers(ev)
            }
        }
        return true
    }

    private fun updatePointers(ev: MotionEvent) {
        if (ev.pointerCount >= 2) {
            x0 = ev.getX(0); y0 = ev.getY(0)
            x1 = ev.getX(1); y1 = ev.getY(1)
            currentD = hypot(x0 - x1, y0 - y1)
        } else {
            x0 = -1f; y0 = -1f; x1 = -1f; y1 = -1f
            currentD = 0f
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.drawColor(Color.BLACK)
        if (x0 >= 0 && x1 >= 0) {
            canvas.drawLine(x0, y0, x1, y1, paintLine)
            canvas.drawCircle(x0, y0, 20f, paintPt)
            canvas.drawCircle(x1, y1, 20f, paintPt)
        }
        canvas.drawText("d = ${"%.1f".format(currentD)} px", 24f, 48f, paintText)
        canvas.drawText("amostras: ${samples.size}", 24f, 92f, paintText)
        canvas.drawText("toque com 2 dedos; solte para finalizar", 24f, 136f, paintText)
    }
}