package com.iniciacaoCientifica.bradicinesia

import android.os.Bundle
import android.widget.SeekBar
import androidx.appcompat.app.AppCompatActivity
import com.iniciacaoCientifica.bradicinesia.databinding.ActivityCalibrationBinding

class CalibrationActivity : AppCompatActivity() {
    private lateinit var vb: ActivityCalibrationBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        vb = ActivityCalibrationBinding.inflate(layoutInflater)
        setContentView(vb.root)

        vb.seekScale.progress = (Units.getScale(this) * 100).toInt()
        updateBarAndLabel()

        vb.seekScale.setOnSeekBarChangeListener(object: SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: android.widget.SeekBar?, progress: Int, fromUser: Boolean) {
                Units.setScale(this@CalibrationActivity, progress / 100f)
                updateBarAndLabel()
            }
            override fun onStartTrackingTouch(seekBar: android.widget.SeekBar?) {}
            override fun onStopTrackingTouch(seekBar: android.widget.SeekBar?) {}
        })

        vb.btnSave.setOnClickListener { finish() }
    }

    private fun updateBarAndLabel() {
        val px = Units.mmToPx(this, 50f)
        vb.bar50mm.layoutParams.width = px.toInt()
        vb.bar50mm.requestLayout()
        val percent = (Units.getScale(this) * 100).toInt()
        vb.tvScale.text = "Escala: ${percent}% | Exibido: ${"%.1f".format(Units.pxToMm(this, px))} mm (alvo: 50 mm)"
    }
}