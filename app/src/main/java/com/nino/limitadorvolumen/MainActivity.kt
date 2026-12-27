package com.nino.limitadorvolumen

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.AudioManager
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private var savedPin = "1234"
    private var maxVolume = 5

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED
            ) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val systemMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val prefs = getSharedPreferences("limitador_prefs", Context.MODE_PRIVATE)
        maxVolume = prefs.getInt("max_vol", systemMax / 3)
        savedPin = prefs.getString("pin", "1234") ?: "1234"

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(64, 64, 64, 64)
        }

        val title = TextView(this).apply {
            text = "Limitador de Volumen"
            textSize = 24f
            gravity = Gravity.CENTER
        }

        val volLabel = TextView(this).apply {
            text = "Límite máximo permitido: $maxVolume / $systemMax"
            textSize = 18f
            setPadding(0, 48, 0, 16)
        }

        val seekBar = SeekBar(this).apply {
            max = systemMax
            progress = maxVolume
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    maxVolume = progress
                    volLabel.text = "Límite máximo permitido: $maxVolume / $systemMax"
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }

        val btnStart = Button(this).apply {
            text = "ACTIVAR PROTECCIÓN"
            setBackgroundColor(Color.parseColor("#2E7D32"))
            setTextColor(Color.WHITE)
            setOnClickListener {
                prefs.edit().putInt("max_vol", maxVolume).apply()
                val intent = Intent(this@MainActivity, VolumeLimiterService::class.java)
                intent.putExtra("MAX_VOLUME", maxVolume)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    startForegroundService(intent)
                } else {
                    startService(intent)
                }
                Toast.makeText(this@MainActivity, "Límite activado en $maxVolume", Toast.LENGTH_SHORT).show()
            }
        }

        val btnStop = Button(this).apply {
            text = "DESACTIVAR (Requiere PIN)"
            setOnClickListener {
                askPinDialog {
                    stopService(Intent(this@MainActivity, VolumeLimiterService::class.java))
                    Toast.makeText(this@MainActivity, "Protección desactivada", Toast.LENGTH_SHORT).show()
                }
            }
        }

        val hint = TextView(this).apply {
            text = "PIN inicial: 1234"
            textSize = 14f
            setPadding(0, 32, 0, 0)
            gravity = Gravity.CENTER
        }

        layout.addView(title)
        layout.addView(volLabel)
        layout.addView(seekBar)
        layout.addView(btnStart)
        layout.addView(btnStop)
        layout.addView(hint)

        setContentView(layout)
    }

    private fun askPinDialog(onSuccess: () -> Unit) {
        val input = EditText(this).apply {
            inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_VARIATION_PASSWORD
            hint = "Ingresa el PIN"
        }
        AlertDialog.Builder(this)
            .setTitle("PIN de Administrador")
            .setView(input)
            .setPositiveButton("Aceptar") { _, _ ->
                if (input.text.toString() == savedPin) {
                    onSuccess()
                } else {
                    Toast.makeText(this, "PIN incorrecto", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }
}
