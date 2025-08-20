package com.iniciacaoCientifica.bradicinesia

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import java.io.File

object CsvExporter {

    fun writeRaw(ctx: Context, samples: List<PinchTestView.Sample>, name: String): File {
        val dir = ctx.getExternalFilesDir(null)!!
        val file = File(dir, name)
        file.printWriter().use { out ->
            out.println("t_ms,d_px,d_mm")
            for (s in samples) {
                val mm = Units.pxToMm(ctx, s.dPx)
                out.println("${s.tMs},${s.dPx},${"%.3f".format(mm)}")
            }
        }
        return file
    }

    fun writeMetricsMm(ctx: Context, m: PinchViewModel.Metrics, hand: String, cadenceHz: Double, name: String): File {
        val dir = ctx.getExternalFilesDir(null)!!
        val file = File(dir, name)
        file.printWriter().use { out ->
            out.println("hand,cadenceHz,samplesCount,durationSec,cycles,meanAmplitude_mm,cvAmplitude,meanCycleTimeMs,cvCycleTime,peakVelMean_mmPerS,fatigueSlopeAmpPerMin_mm,phaseMeanMs,phaseSdMs,phaseMeanDeg,phaseSdDeg")
            out.println("${hand},${"%.2f".format(cadenceHz)},${m.samplesCount},${"%.2f".format(m.durationSec)},${m.cycles}," +
                        "${"%.2f".format(m.meanAmplitudeMm)},${"%.4f".format(m.cvAmplitude)}," +
                        "${"%.1f".format(m.meanCycleTimeMs)},${"%.4f".format(m.cvCycleTime)}," +
                        "${"%.2f".format(m.peakVelMeanMmPerS)},${"%.2f".format(m.fatigueSlopeAmpPerMinMm)}," +
                        "${m.phaseMeanMs?.let { "%.1f".format(it) } ?: ""}," +
                        "${m.phaseSdMs?.let { "%.1f".format(it) } ?: ""}," +
                        "${m.phaseMeanDeg?.let { "%.1f".format(it) } ?: ""}," +
                        "${m.phaseSdDeg?.let { "%.1f".format(it) } ?: ""}")
        }
        return file
    }

    fun shareMultiple(ctx: Context, files: List<File>) {
        val uris = files.map { FileProvider.getUriForFile(ctx, "${ctx.packageName}.provider", it) }
        val it = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = "text/csv"
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(uris))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        ctx.startActivity(Intent.createChooser(it, "Compartilhar arquivos"))
    }
}