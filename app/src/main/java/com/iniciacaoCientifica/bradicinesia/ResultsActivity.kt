package com.iniciacaoCientifica.bradicinesia

import android.os.Bundle
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.iniciacaoCientifica.bradicinesia.databinding.ActivityResultsBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ResultsActivity : AppCompatActivity() {

    private lateinit var vb: ActivityResultsBinding
    private var samples: ArrayList<PinchTestView.Sample> = arrayListOf()
    private val vm = PinchViewModel()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vb = ActivityResultsBinding.inflate(layoutInflater)
        setContentView(vb.root)

        @Suppress("DEPRECATION")
        val s = intent.getSerializableExtra("samples")
        samples = (s as? ArrayList<PinchTestView.Sample>) ?: arrayListOf()

        val hand = intent.getStringExtra("hand") ?: "Direita"
        val cadenceHz = intent.getDoubleExtra("cadenceHz", 0.0)

        vb.chart.setData(samples)

        val mode = if (cadenceHz > 0.0) "Cadenciado (${String.format(Locale.US, "%.1f", cadenceHz)} Hz)" else "Livre"
        vb.tvHeader.text = "Mão: ${hand}    Modo: ${mode}"

        val metrics = vm.computeMmWithPhase(this, samples, if (cadenceHz>0) cadenceHz else null)
        vb.tvMetrics.text = buildString {
            appendLine("Amostras: ${metrics.samplesCount}")
            appendLine("Duração (s): ${"%.2f".format(metrics.durationSec)}")
            appendLine("Ciclos: ${metrics.cycles}")
            appendLine("Amplitude média: ${"%.2f".format(metrics.meanAmplitudeMm)} mm  (CV: ${"%.3f".format(metrics.cvAmplitude)})")
            appendLine("Tempo ciclo médio: ${"%.0f".format(metrics.meanCycleTimeMs)} ms  (CV: ${"%.3f".format(metrics.cvCycleTime)})")
            appendLine("Pico de velocidade médio: ${"%.2f".format(metrics.peakVelMeanMmPerS)} mm/s")
            appendLine("Fadiga (amplitude): ${"%.2f".format(metrics.fatigueSlopeAmpPerMinMm)} mm/min")
            if (metrics.phaseMeanMs != null) {
                appendLine("Erro de fase (pico vs metrônomo): média ${"%.1f".format(metrics.phaseMeanMs)} ms  DP ${"%.1f".format(metrics.phaseSdMs)} ms  |  média ${"%.1f".format(metrics.phaseMeanDeg)}°  DP ${"%.1f".format(metrics.phaseSdDeg)}°")
            }
        }

        vb.btnExport.setOnClickListener {
            if (samples.isEmpty()) {
                Toast.makeText(this, "Sem dados para exportar.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val ts = timestamp()
            val raw = CsvExporter.writeRaw(this, samples, "pinch_${ts}.csv")
            val m = CsvExporter.writeMetricsMm(this, metrics, hand, cadenceHz, "pinch_metrics_${ts}.csv")
            Toast.makeText(this, "Salvos:\n${raw.name}\n${m.name}", Toast.LENGTH_LONG).show()
        }

        vb.btnShare.setOnClickListener {
            if (samples.isEmpty()) {
                Toast.makeText(this, "Sem dados para compartilhar.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val ts = timestamp()
            val raw = CsvExporter.writeRaw(this, samples, "pinch_${ts}.csv")
            val m = CsvExporter.writeMetricsMm(this, metrics, hand, cadenceHz, "pinch_metrics_${ts}.csv")
            CsvExporter.shareMultiple(this, listOf(raw, m))
        }

        vb.btnPdf.setOnClickListener {
            if (samples.isEmpty()) {
                Toast.makeText(this, "Sem dados para PDF.", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }
            val pdf = PdfExporter.createReport(this, samples, metrics, hand, cadenceHz)
            PdfExporter.share(this, pdf)
        }
    }

    private fun timestamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
}