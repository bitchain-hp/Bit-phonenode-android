package id.bitchain.node

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import id.bitchain.node.service.BitNodeService

class MainActivity : AppCompatActivity() {

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { startNodeService() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val status = TextView(this).apply {
            text = "Bit PhoneNode Native APK (Nearby P2P)"
            textSize = 18f
            setPadding(48, 96, 48, 32)
        }
        val btnStart = Button(this).apply {
            text = "Aktifkan Node & Nearby Sync"
            setOnClickListener { requestPermissionsAndStart() }
        }
        val btnMine = Button(this).apply {
            text = "Tambang 1 Blok & Broadcast"
            setOnClickListener {
                val i = Intent(this@MainActivity, BitNodeService::class.java).apply {
                    action = "ACTION_MINE_STEP"
                }
                startService(i)
            }
        }

        val layout = android.widget.LinearLayout(this).apply {
            orientation = android.widget.LinearLayout.VERTICAL
            setPadding(32, 32, 32, 32)
            addView(status)
            addView(btnStart)
            addView(btnMine)
        }
        setContentView(layout)
    }

    private fun requestPermissionsAndStart() {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms += Manifest.permission.BLUETOOTH_SCAN
            perms += Manifest.permission.BLUETOOTH_ADVERTISE
            perms += Manifest.permission.BLUETOOTH_CONNECT
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms += Manifest.permission.NEARBY_WIFI_DEVICES
        }
        permLauncher.launch(perms.toTypedArray())
    }

    private fun startNodeService() {
        val intent = Intent(this, BitNodeService::class.java)
        startForegroundService(intent)
    }
}
