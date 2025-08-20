package com.iniciacaoCientifica.bradicinesia

import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import java.io.File
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.max

object PdfExporter {

    fun createReport(ctx: Context, samples: List<PinchTestView.Sample>, m: PinchViewModel.Metrics, hand: String, cadenceHz: Double): File {
        val pdf = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdf.startPage(pageInfo)
        val c = page.canvas

        val pTitle = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 18f; typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD) }
        val pText = Paint(Paint.ANTI_ALIAS_FLAG).apply { textSize = 12f }
        val pChart = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; style = Paint.Style.STROKE; strokeWidth = 1.5f }
        val pAxis = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.DKGRAY; strokeWidth = 1f }

        var y = 40f
        c.drawText("Relatório de Pinça - Bradicinesia", 40f, y, pTitle); y += 24f
        c.drawText("Data: " + SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault()).format(Date()), 40f, y, pText); y += 18f
        val mode = if (cadenceHz > 0) "Cadenciado (${String.format(Locale.US, "%.1f", cadenceHz)} Hz)" else "Livre"
        c.drawText("Mão: $hand   Modo: $mode", 40f, y, pText); y += 18f
        c.drawText("Amostras: ${m.samplesCount}   Duração: ${"%.1f".format(m.durationSec)} s   Ciclos: ${m.cycles}", 40f, y, pText); y += 18f

        val left = 40f; val top = y + 10f; val right = 555f; val bottom = top + 220f
        c.drawRect(left, top, right, bottom, pAxis)

        val t = samples.map { it.tMs / 1000.0 }
        val ymm = samples.map { Units.pxToMm(ctx, it.dPx).toDouble() }
        if (t.isNotEmpty()) {
            val tMax = t.last()
            val yMin = ymm.minOrNull() ?: 0.0
            val yMax = ymm.maxOrNull() ?: 1.0
            val ySpan = max(1e-6, yMax - yMin)
            var xPrev = left
            var yPrev = (bottom - ((ymm[0]-yMin)/ySpan) * (bottom-top)).toFloat()
            for (i in 1 until t.size) {
                val x = (t[i] / max(1e-6, tMax)) * (right-left) + left
                val yy = (bottom - ((ymm[i]-yMin)/ySpan) * (bottom-top)).toFloat()
                c.drawLine(xPrev, yPrev, x.toFloat(), yy, pChart)
                xPrev = x.toFloat(); yPrev = yy
            }
        }

        y = bottom + 24f
        val lines = mutableListOf(
            "Amplitude média: ${"%.2f".format(m.meanAmplitudeMm)} mm   (CV: ${"%.3f".format(m.cvAmplitude)})",
            "Tempo de ciclo médio: ${"%.0f".format(m.meanCycleTimeMs)} ms   (CV: ${"%.3f".format(m.cvCycleTime)})",
            "Pico de velocidade médio: ${"%.2f".format(m.peakVelMeanMmPerS)} mm/s",
            "Fadiga (inclinação da amplitude): ${"%.2f".format(m.fatigueSlopeAmpPerMinMm)} mm/min"
        )
        for (ln in lines) { c.drawText(ln, 40f, y, pText); y += 18f }

        if (m.phaseMeanMs != null && m.phaseSdMs != null && m.phaseMeanDeg != null && m.phaseSdDeg != null) {
            c.drawText("Erro de fase (pico vs metrônomo): média ${"%.1f".format(m.phaseMeanMs)} ms  DP ${"%.1f".format(m.phaseSdMs)} ms  |  média ${"%.1f".format(m.phaseMeanDeg)}°  DP ${"%.1f".format(m.phaseSdDeg)}°", 40f, y, pText); y += 18f
        }

        pdf.finishPage(page)

        val ts = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
        val file = File(ctx.getExternalFilesDir(null), "pinch_report_${ts}.pdf")
        file.outputStream().use { pdf.writeTo(it) }
        pdf.close()
        return file
    }

    fun share(ctx: Context, file: File) {
        val uri = FileProvider.getUriForFile(ctx, "${ctx.packageName}.provider", file)
        val it = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(it, "Compartilhar relatório PDF"))
    }
}