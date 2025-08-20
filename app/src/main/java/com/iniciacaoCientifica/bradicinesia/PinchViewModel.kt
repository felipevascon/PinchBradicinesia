package com.iniciacaoCientifica.bradicinesia

import androidx.lifecycle.ViewModel
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

class PinchViewModel : ViewModel() {

    data class Metrics(
        val samplesCount: Int,
        val durationSec: Double,
        val cycles: Int,
        val meanAmplitudeMm: Double,
        val cvAmplitude: Double,
        val meanCycleTimeMs: Double,
        val cvCycleTime: Double,
        val peakVelMeanMmPerS: Double,
        val fatigueSlopeAmpPerMinMm: Double,
        val phaseMeanMs: Double? = null,
        val phaseSdMs: Double? = null,
        val phaseMeanDeg: Double? = null,
        val phaseSdDeg: Double? = null
    )

    fun computeMmWithPhase(ctx: android.content.Context, samples: List<PinchTestView.Sample>, cadenceHz: Double?): Metrics {
        val base = computeMm(ctx, samples)
        if (cadenceHz == null || cadenceHz <= 0.0) return base
        val t = samples.map { it.tMs / 1000.0 }
        val dmm = samples.map { Units.pxToMm(ctx, it.dPx).toDouble() }.toMutableList()
        smoothMovingAvg(dmm, 5)
        val peaks = findPeaks(dmm, 3)
        if (peaks.isEmpty()) return base

        val T = 1.0 / cadenceHz
        val phasesMs = peaks.map { ti ->
            val tp = t[ti]
            val k = kotlin.math.round(tp / T)
            val delta = tp - k * T
            delta * 1000.0
        }
        val mean = phasesMs.average()
        val sd = stddev(phasesMs)
        val meanDeg = mean / (T * 1000.0) * 360.0
        val sdDeg = sd / (T * 1000.0) * 360.0
        return base.copy(phaseMeanMs = mean, phaseSdMs = sd, phaseMeanDeg = meanDeg, phaseSdDeg = sdDeg)
    }

    fun computeMm(ctx: android.content.Context, samples: List<PinchTestView.Sample>): Metrics {
        if (samples.size < 8) return Metrics(
            samplesCount = samples.size, durationSec = 0.0, cycles = 0,
            meanAmplitudeMm = 0.0, cvAmplitude = 0.0,
            meanCycleTimeMs = 0.0, cvCycleTime = 0.0,
            peakVelMeanMmPerS = 0.0, fatigueSlopeAmpPerMinMm = 0.0
        )

        val t = samples.map { it.tMs / 1000.0 }
        val dmm = samples.map { Units.pxToMm(ctx, it.dPx).toDouble() }.toMutableList()

        smoothMovingAvg(dmm, window = 5)

        val peaks = findPeaks(dmm, neigh = 3)
        val troughs = findTroughs(dmm, neigh = 3)

        val cyclesIdx = pairCycles(troughs, peaks)

        val amplitudes = cyclesIdx.map { (iMin, iMax) -> dmm[iMax] - dmm[iMin] }
        val cycleTimesMs = cyclesIdx.map { (iMin, iMax) -> (t[iMax] - t[iMin]) * 1000.0 }

        val v = deriv(t, dmm) // mm/s
        val peakVels = cyclesIdx.map { (iMin, iMax) ->
            var m = 0.0
            for (i in max(1, iMin) .. min(v.lastIndex-1, iMax)) m = max(m, abs(v[i]))
            m
        }

        val slopePerSec = linearSlope(t, dmm) // mm/s
        val slopePerMin = slopePerSec * 60.0

        val durSec = (samples.last().tMs - samples.first().tMs) / 1000.0

        return Metrics(
            samplesCount = samples.size,
            durationSec = durSec,
            cycles = cyclesIdx.size,
            meanAmplitudeMm = amplitudes.averageOr0(),
            cvAmplitude = cv(amplitudes),
            meanCycleTimeMs = cycleTimesMs.averageOr0(),
            cvCycleTime = cv(cycleTimesMs),
            peakVelMeanMmPerS = peakVels.averageOr0(),
            fatigueSlopeAmpPerMinMm = slopePerMin
        )
    }

    private fun stddev(a: List<Double>): Double {
        if (a.size < 2) return 0.0
        val mean = a.average()
        var s2 = 0.0
        for (v in a) s2 += (v - mean) * (v - mean)
        return kotlin.math.sqrt(s2 / (a.size - 1))
    }

    private fun smoothMovingAvg(x: MutableList<Double>, window: Int) {
        if (window <= 1) return
        val out = x.toMutableList()
        val n = x.size
        val w = window
        for (i in 0 until n) {
            val a = max(0, i - w)
            val b = min(n - 1, i + w)
            var s = 0.0
            var c = 0
            for (k in a..b) { s += x[k]; c++ }
            out[i] = s / c
        }
        for (i in 0 until n) x[i] = out[i]
    }

    private fun findPeaks(y: List<Double>, neigh: Int): List<Int> {
        val idx = mutableListOf<Int>()
        for (i in neigh until y.size - neigh) {
            var isPeak = true
            for (k in 1..neigh) if (!(y[i] > y[i-k] && y[i] > y[i+k])) { isPeak = false; break }
            if (isPeak) idx.add(i)
        }
        return idx
    }

    private fun findTroughs(y: List<Double>, neigh: Int): List<Int> {
        val idx = mutableListOf<Int>()
        for (i in neigh until y.size - neigh) {
            var isMin = true
            for (k in 1..neigh) if (!(y[i] < y[i-k] && y[i] < y[i+k])) { isMin = false; break }
            if (isMin) idx.add(i)
        }
        return idx
    }

    private fun pairCycles(troughs: List<Int>, peaks: List<Int>): List<Pair<Int,Int>> {
        val all = (troughs.map { it to 0 } + peaks.map { it to 1 }).sortedBy { it.first }
        val out = mutableListOf<Pair<Int,Int>>()
        var lastMin: Int? = null
        for ((i, typ) in all) {
            if (typ == 0) lastMin = i
            else if (typ == 1 && lastMin != null && i > lastMin!!) {
                out.add(lastMin!! to i)
                lastMin = null
            }
        }
        return out
    }

    private fun deriv(t: List<Double>, y: List<Double>): List<Double> {
        val n = y.size
        if (n < 3) return List(n) { 0.0 }
        val v = MutableList(n) { 0.0 }
        for (i in 1 until n-1) {
            val dt = (t[i+1] - t[i-1])
            v[i] = if (dt != 0.0) (y[i+1] - y[i-1]) / dt else 0.0
        }
        v[0] = v[1]; v[n-1] = v[n-2]
        return v
    }

    private fun linearSlope(x: List<Double>, y: List<Double>): Double {
        val n = min(x.size, y.size)
        if (n < 2) return 0.0
        val mx = x.average(); val my = y.average()
        var num = 0.0; var den = 0.0
        for (i in 0 until n) {
            val dx = x[i] - mx
            num += dx * (y[i] - my)
            den += dx * dx
        }
        return if (den == 0.0) 0.0 else num / den
    }

    private fun List<Double>.averageOr0(): Double = if (isNotEmpty()) average() else 0.0
    private fun cv(a: List<Double>): Double {
        if (a.size < 2) return 0.0
        val mean = a.average()
        if (mean == 0.0) return 0.0
        var s2 = 0.0
        for (v in a) s2 += (v - mean) * (v - mean)
        val sd = sqrt(s2 / (a.size - 1))
        return (sd / mean)
    }
}