package id.bitchain.node.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.IBinder
import androidx.core.app.NotificationCompat
import id.bitchain.node.core.BitCoreNative
import id.bitchain.node.net.NearbySyncManager
import org.json.JSONObject
import java.util.UUID

class BitNodeService : Service() {
    private val peerId = "bit-peer-" + UUID.randomUUID().toString().take(8)
    private var localHeight = 0L
    private var localHeadHash = "0".repeat(64)
    private var syncManager: NearbySyncManager? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
        startForeground(101, buildNotification("Peers: 0 • #0"))

        syncManager = NearbySyncManager(
            context = this,
            localPeerId = peerId,
            getLocalHeight = { localHeight },
            getLocalHeadHash = { localHeadHash },
            onPayloadJson = { _, msg -> handlePeerMessage(msg) },
            onPeersChanged = { peers ->
                val nm = getSystemService(NotificationManager::class.java)
                nm.notify(101, buildNotification("Peers: ${peers.size} • #$localHeight"))
            }
        )
        syncManager?.start()
    }

    private fun handlePeerMessage(msg: JSONObject) {
        when (msg.optString("type")) {
            "HELLO" -> {
                val remoteHeight = msg.optLong("height", 0L)
                if (remoteHeight > localHeight) {
                    val req = JSONObject().apply {
                        put("type", "GET_BLOCKS")
                        put("fromHeight", localHeight + 1)
                        put("limit", 25)
                    }
                    syncManager?.broadcastJson(req)
                }
            }
            "BLOCKS" -> {
                val blocks = msg.optJSONArray("blocks") ?: return
                if (blocks.length() > 0) {
                    val last = blocks.getJSONObject(blocks.length() - 1)
                    val idx = last.optLong("index", localHeight)
                    val hash = last.optString("hash", localHeadHash)
                    if (idx > localHeight && hash.length == 64) {
                        localHeight = idx
                        localHeadHash = hash
                    }
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == "ACTION_MINE_STEP") {
            val nextHeight = localHeight + 1
            val reward = BitCoreNative.blockRewardUnits(
                nextHeight,
                localHeight * BitCoreNative.INITIAL_REWARD_UNITS
            )
            val hash = BitCoreNative.dsha256Hex("$localHeadHash|$nextHeight|$peerId".toByteArray())
            localHeight = nextHeight
            localHeadHash = hash
            val payload = JSONObject().apply {
                put("type", "BLOCKS")
                put(
                    "blocks",
                    org.json.JSONArray().put(
                        JSONObject().apply {
                            put("index", localHeight)
                            put("hash", localHeadHash)
                            put("rewardUnits", reward.toString())
                        }
                    )
                )
            }
            syncManager?.broadcastJson(payload)
        }
        return START_STICKY
    }

    override fun onDestroy() {
        syncManager?.stop()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createChannel() {
        val ch = NotificationChannel(
            "bit_node_ch",
            "Bit PhoneNode Service",
            NotificationManager.IMPORTANCE_LOW
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
    }

    private fun buildNotification(text: String): Notification =
        NotificationCompat.Builder(this, "bit_node_ch")
            .setContentTitle("Bit PhoneNode (bit...)")
            .setContentText(text)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setOngoing(true)
            .build()
}
