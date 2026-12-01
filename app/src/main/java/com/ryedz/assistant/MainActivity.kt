package com.ryedz.assistant

import android.content.Intent
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var etApiKey: EditText
    private lateinit var etModel: EditText
    private lateinit var etBackendUrl: EditText
    private lateinit var tvStatus: TextView

    private val captureLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val i = Intent(this, ScreenCaptureService::class.java).apply {
                putExtra("resultCode", result.resultCode)
                putExtra("data", result.data)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                startForegroundService(i) else startService(i)
            tvStatus.text = "Status: capture aktif"
        } else {
            Toast.makeText(this, "Izin capture ditolak", Toast.LENGTH_SHORT).show()
        }
    }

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
            startActivity(Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:$packageName")
            ))
        }

        if (Build.VERSION.SDK_INT >= 33) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 1)
        }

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
                startActivity(Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                ))
                return@setOnClickListener
            }
            val i = Intent(this, FloatingService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                startForegroundService(i) else startService(i)
            tvStatus.text = "Status: overlay aktif"
            Toast.makeText(this, "Overlay dimulai", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnStopOverlay).setOnClickListener {
            stopService(Intent(this, FloatingService::class.java))
            tvStatus.text = "Status: overlay dihentikan"
            Toast.makeText(this, "Overlay dihentikan", Toast.LENGTH_SHORT).show()
        }

        findViewById<Button>(R.id.btnStartCrop).setOnClickListener {
            val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
            captureLauncher.launch(mpm.createScreenCaptureIntent())
        }
    }
}
