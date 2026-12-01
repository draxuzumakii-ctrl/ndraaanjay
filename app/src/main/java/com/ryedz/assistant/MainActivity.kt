package com.ryedz.assistant

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {
    private lateinit var etApiKey: EditText
    private lateinit var etModel: EditText
    private lateinit var etBackendUrl: EditText
    private lateinit var tvStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        etApiKey = findViewById(R.id.etApiKey)
        etModel = findViewById(R.id.etModel)
        etBackendUrl = findViewById(R.id.etBackendUrl)
        tvStatus = findViewById(R.id.tvStatus)

        etApiKey.setText(GeminiHelper.getApiKey(this))
        etModel.setText(GeminiHelper.getModel(this))
        etBackendUrl.setText(GeminiHelper.getBackendUrl(this))

        if (!Settings.canDrawOverlays(this)) {
            tvStatus.text = "Status: izin overlay belum aktif"
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
        }
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)

        findViewById<Button>(R.id.btnSaveCfg).setOnClickListener {
            GeminiHelper.setApiKey(this, etApiKey.text.toString().trim())
            GeminiHelper.setModel(this, etModel.text.toString().trim())
            GeminiHelper.setBackendUrl(this, etBackendUrl.text.toString().trim())
            tvStatus.text = "Status: konfigurasi disimpan"
            Toast.makeText(this, "Tersimpan", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnStartOverlay).setOnClickListener {
            if (!Settings.canDrawOverlays(this)) {
                Toast.makeText(this, "Aktifkan izin overlay dulu", Toast.LENGTH_SHORT).show()
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
                return@setOnClickListener
            }
            val i = Intent(this, FloatingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(i) else startService(i)
            tvStatus.text = "Status: overlay aktif"
        }

        findViewById<Button>(R.id.btnStopOverlay).setOnClickListener {
            stopService(Intent(this, FloatingService::class.java))
            tvStatus.text = "Status: overlay dihentikan"
        }

        findViewById<Button>(R.id.btnStartCrop).setOnClickListener {
            startActivity(Intent(this, CropOverlayActivity::class.java))
        }
    }
}
