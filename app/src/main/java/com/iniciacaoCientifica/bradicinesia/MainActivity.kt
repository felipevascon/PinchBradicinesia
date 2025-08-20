package com.iniciacaoCientifica.bradicinesia

import android.content.Intent
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.ArrayAdapter
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import com.iniciacaoCientifica.bradicinesia.databinding.ActivityMainBinding

class MainActivity : AppCompatActivity() {

    private lateinit var vb: ActivityMainBinding
    private val vm: PinchViewModel by viewModels()

    private val ui = Handler(Looper.getMainLooper())
    private var runningBeat = false
    private var periodMs: Long = 500
    private val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 80)

    private val beatRunnable = object : Runnable {
        override fun run() {
            if (!runningBeat) return
            tone.startTone(ToneGenerator.TONE_PROP_BEEP, 80)
            ui.postDelayed(this, periodMs)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vb = ActivityMainBinding.inflate(layoutInflater)
        setContentView(vb.root)

        // Spinner options 2.0 / 2.5 / 3.0 Hz
        val options = listOf("2.0 Hz", "2.5 Hz", "3.0 Hz")
        vb.spinnerHz.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, options)
        vb.spinnerHz.isEnabled = false
        vb.cbCadence.setOnCheckedChangeListener { _, checked ->
            vb.spinnerHz.isEnabled = checked
            if (!checked) stopBeat()
        }

        vb.pinchView.onTrialFinished = { samples ->
            stopBeat()
            val hand = if (vb.rbRight.isChecked) "Direita" else "Esquerda"
            val cadence = if (vb.cbCadence.isChecked) selectedHz() else 0.0
            val it = Intent(this, ResultsActivity::class.java).apply {
                putExtra("samples", ArrayList(samples))
                putExtra("hand", hand)
                putExtra("cadenceHz", cadence)
            }
            startActivity(it)
        }

        vb.btnStart.setOnClickListener {
            vb.pinchView.reset()
            vb.tvStatus.text = "Status: aguardando toque com 2 dedos…"
            if (vb.cbCadence.isChecked) {
                val hz = selectedHz()
                periodMs = (1000.0 / hz).toLong()
                startBeat()
            } else {
                stopBeat()
            }
        }

        vb.btnCalibrate.setOnClickListener {
            startActivity(Intent(this, CalibrationActivity::class.java))
        }
    }

    override fun onPause() { super.onPause(); stopBeat() }

    private fun startBeat() {
        if (runningBeat) return
        runningBeat = true
        ui.post(beatRunnable)
    }
    private fun stopBeat() {
        runningBeat = false
        ui.removeCallbacks(beatRunnable)
    }

    private fun selectedHz(): Double {
        val sel = vb.spinnerHz.selectedItem?.toString() ?: "2.0 Hz"
        return sel.substringBefore(" ").toDoubleOrNull() ?: 2.0
    }
}