package id.bitchain.node

import android.Manifest
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import id.bitchain.node.core.BitCoreNative
import id.bitchain.node.service.BitNodeService

class MainActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvChainInfo: TextView
    private lateinit var tvLog: TextView
    private var localBlocksMined = 0L

    private val permLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { startNodeService() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val bgDark = Color.parseColor("#0B0912")
        val cardBg = Color.parseColor("#161124")
        val borderPurple = Color.parseColor("#3B286B")
        val purplePrimary = Color.parseColor("#7C3AED")
        val purpleAccent = Color.parseColor("#A78BFA")
        val textMuted = Color.parseColor("#A1A1AA")

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(bgDark)
            setPadding(40, 64, 40, 48)
        }

        // Header badge + title
        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 32)
        }

        val badge = TextView(this).apply {
            text = "BIT"
            setTextColor(Color.WHITE)
            textSize = 16f
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(purplePrimary)
            }
            layoutParams = LinearLayout.LayoutParams(108, 108)
        }

        val titleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(28, 0, 0, 0)
        }

        val tvTitle = TextView(this).apply {
            text = "Bit PhoneNode"
            setTextColor(Color.WHITE)
            textSize = 22f
            typeface = Typeface.DEFAULT_BOLD
        }

        val tvSubtitle = TextView(this).apply {
            text = "Native Android • Nearby P2P • ${BitCoreNative.CHAIN_ID}"
            setTextColor(purpleAccent)
            textSize = 12f
        }

        titleBox.addView(tvTitle)
        titleBox.addView(tvSubtitle)
        headerRow.addView(badge)
        headerRow.addView(titleBox)
        root.addView(headerRow)

        // Metrics card
        val metricsCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardDrawable(cardBg, borderPurple, 28f)
            setPadding(32, 28, 32, 28)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 28 }
        }

        tvStatus = TextView(this).apply {
            text = "● Node Standby (Foreground Service Off)"
            setTextColor(textMuted)
            textSize = 14f
            typeface = Typeface.DEFAULT_BOLD
        }

        tvChainInfo = TextView(this).apply {
            text = "Prefix: ${BitCoreNative.PREFIX}...  |  Halving: ${BitCoreNative.HALVING_INTERVAL} bl\nReward Awal: 10 BIT  |  Max: 2,100,000 BIT\nBlok Lokal: #0"
            setTextColor(Color.parseColor("#E4E4E7"))
            textSize = 13f
            setLineSpacing(8f, 1.1f)
            setPadding(0, 18, 0, 0)
        }

        metricsCard.addView(tvStatus)
        metricsCard.addView(tvChainInfo)
        root.addView(metricsCard)

        // Action buttons
        val btnStart = Button(this).apply {
            text = "Aktifkan Node & Nearby Sync"
            setTextColor(Color.WHITE)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            background = cardDrawable(purplePrimary, purpleAccent, 24f)
            setPadding(24, 34, 24, 34)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20 }
            setOnClickListener { requestPermissionsAndStart() }
        }

        val btnMine = Button(this).apply {
            text = "Tambang 1 Blok & Broadcast"
            setTextColor(purpleAccent)
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            isAllCaps = false
            background = cardDrawable(Color.parseColor("#1D1633"), borderPurple, 24f)
            setPadding(24, 32, 24, 32)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 28 }
            setOnClickListener {
                val i = Intent(this@MainActivity, BitNodeService::class.java).apply {
                    action = "ACTION_MINE_STEP"
                }
                startService(i)
                localBlocksMined += 1
                refreshChainText()
                appendLog("Mine step #$localBlocksMined dikirim ke BitNodeService.")
            }
        }

        root.addView(btnStart)
        root.addView(btnMine)

        // Activity log panel
        val logCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardDrawable(Color.parseColor("#110D1C"), Color.parseColor("#271C45"), 24f)
            setPadding(28, 24, 28, 24)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val tvLogLabel = TextView(this).apply {
            text = "ACTIVITY LOG"
            setTextColor(purpleAccent)
            textSize = 11f
            typeface = Typeface.DEFAULT_BOLD
            setPadding(0, 0, 0, 12)
        }

        tvLog = TextView(this).apply {
            text = "• Siap menyinkronkan peer Nearby P2P_CLUSTER."
            setTextColor(textMuted)
            textSize = 12f
            setLineSpacing(6f, 1.15f)
        }

        logCard.addView(tvLogLabel)
        logCard.addView(tvLog)
        root.addView(logCard)

        setContentView(root)
    }

    private fun cardDrawable(fillColor: Int, strokeColor: Int, radiusPx: Float): GradientDrawable =
        GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx
            setColor(fillColor)
            setStroke(3, strokeColor)
        }

    private fun refreshChainText() {
        tvChainInfo.text =
            "Prefix: ${BitCoreNative.PREFIX}...  |  Halving: ${BitCoreNative.HALVING_INTERVAL} bl\n" +
                "Reward Awal: 10 BIT  |  Max: 2,100,000 BIT\n" +
                "Blok Lokal: #$localBlocksMined"
    }

    private fun appendLog(line: String) {
        val lines = (listOf("• $line") + tvLog.text.toString().lines()).take(5)
        tvLog.text = lines.joinToString("\n")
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
        tvStatus.text = "● Node Aktif (Foreground Service Running)"
        tvStatus.setTextColor(Color.parseColor("#34D399"))
        appendLog("Foreground service & Nearby discovery dimulai.")
    }
}
