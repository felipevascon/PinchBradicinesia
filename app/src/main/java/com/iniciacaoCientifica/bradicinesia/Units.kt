package com.iniciacaoCientifica.bradicinesia

import android.content.Context
import android.util.DisplayMetrics
import kotlin.math.max
import kotlin.math.min

object Units {
    private const val PREF = "calib"
    private const val KEY = "mm_scale"

    fun getScale(ctx: Context): Float {
        val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        return sp.getFloat(KEY, 1f)
    }

    fun setScale(ctx: Context, scale: Float) {
        val sp = ctx.getSharedPreferences(PREF, Context.MODE_PRIVATE)
        val clamped = min(2f, max(0f, scale))
        sp.edit().putFloat(KEY, clamped).apply()
    }

    fun pxToMm(ctx: Context, px: Float): Float {
        val dm: DisplayMetrics = ctx.resources.displayMetrics
        val dpi = (dm.xdpi + dm.ydpi) / 2f
        val mmPerPx = 25.4f / dpi
        return px * mmPerPx * getScale(ctx)
    }

    fun mmToPx(ctx: Context, mm: Float): Float {
        val dm: DisplayMetrics = ctx.resources.displayMetrics
        val dpi = (dm.xdpi + dm.ydpi) / 2f
        val pxPerMm = dpi / 25.4f
        return mm * pxPerMm * getScale(ctx)
    }
}