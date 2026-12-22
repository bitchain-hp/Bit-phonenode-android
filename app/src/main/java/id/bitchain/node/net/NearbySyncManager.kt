package id.bitchain.node.net

import android.content.Context
import com.google.android.gms.nearby.Nearby
import com.google.android.gms.nearby.connection.*
import id.bitchain.node.core.BitCoreNative
import org.json.JSONObject

class NearbySyncManager(
    context: Context,
    private val localPeerId: String,
    private val getLocalHeight: () -> Long,
    private val getLocalHeadHash: () -> String,
    private val onPayloadJson: (endpointId: String, json: JSONObject) -> Unit,
    private val onPeersChanged: (List<String>) -> Unit
) {
    private val client = ConnectionsClientOrProxy(context)
    private val serviceId = "id.bitchain.node.bit_mesh"
    private val strategy = Strategy.P2P_CLUSTER
    private val connectedEndpoints = mutableSetOf<String>()

    private val payloadCallback = object : PayloadCallback() {
        override fun onPayloadReceived(endpointId: String, payload: Payload) {
            if (payload.type != Payload.Type.BYTES) return
            val bytes = payload.asBytes() ?: return
            runCatching {
                val obj = JSONObject(String(bytes, Charsets.UTF_8))
                onPayloadJson(endpointId, obj)
            }
        }

        override fun onPayloadTransferUpdate(endpointId: String, update: PayloadTransferUpdate) {}
    }

    private val connectionLifecycleCallback = object : ConnectionLifecycleCallback() {
        override fun onConnectionInitiated(endpointId: String, info: ConnectionInfo) {
            client.acceptConnection(endpointId, payloadCallback)
        }

        override fun onConnectionResult(endpointId: String, result: ConnectionResolution) {
            if (result.status.isSuccess) {
                connectedEndpoints.add(endpointId)
                onPeersChanged(connectedEndpoints.toList())
                sendHello(endpointId)
            }
        }

        override fun onDisconnected(endpointId: String) {
            connectedEndpoints.remove(endpointId)
            onPeersChanged(connectedEndpoints.toList())
        }
    }

    private val endpointDiscoveryCallback = object : EndpointDiscoveryCallback() {
        override fun onEndpointFound(endpointId: String, info: DiscoveredEndpointInfo) {
            if (!info.endpointName.startsWith("bit|")) return
            val remotePeer = info.endpointName.split("|").getOrNull(1) ?: endpointId
            if (localPeerId < remotePeer && !connectedEndpoints.contains(endpointId)) {
                client.requestConnection(
                    endpointName(),
                    endpointId,
                    connectionLifecycleCallback
                )
            }
        }

        override fun onEndpointLost(endpointId: String) {
            connectedEndpoints.remove(endpointId)
            onPeersChanged(connectedEndpoints.toList())
        }
    }

    private fun endpointName(): String =
        "bit|${localPeerId.takeLast(8)}|${getLocalHeight()}"

    fun start() {
        client.startAdvertising(
            endpointName(),
            serviceId,
            connectionLifecycleCallback,
            AdvertisingOptions.Builder().setStrategy(strategy).build()
        )
        client.startDiscovery(
            serviceId,
            endpointDiscoveryCallback,
            DiscoveryOptions.Builder().setStrategy(strategy).build()
        )
    }

    fun stop() {
        client.stopAdvertising()
        client.stopDiscovery()
        client.stopAllEndpoints()
        connectedEndpoints.clear()
        onPeersChanged(emptyList())
    }

    fun sendHello(endpointId: String) {
        val msg = JSONObject().apply {
            put("type", "HELLO")
            put("chainId", BitCoreNative.CHAIN_ID)
            put("prefix", BitCoreNative.PREFIX)
            put("peerId", localPeerId)
            put("height", getLocalHeight())
            put("headHash", getLocalHeadHash())
        }
        client.sendPayload(endpointId, Payload.fromBytes(msg.toString().toByteArray(Charsets.UTF_8)))
    }

    fun broadcastJson(obj: JSONObject) {
        val bytes = obj.toString().toByteArray(Charsets.UTF_8)
        for (ep in connectedEndpoints.toList()) {
            client.sendPayload(ep, Payload.fromBytes(bytes))
        }
    }

    private class ConnectionsClientOrProxy(context: Context) {
        private val inner = Nearby.getConnectionsClient(context)
        fun startAdvertising(name: String, id: String, cb: ConnectionLifecycleCallback, opts: AdvertisingOptions) =
            inner.startAdvertising(name, id, cb, opts)
        fun startDiscovery(id: String, cb: EndpointDiscoveryCallback, opts: DiscoveryOptions) =
            inner.startDiscovery(id, cb, opts)
        fun stopAdvertising() = inner.stopAdvertising()
        fun stopDiscovery() = inner.stopDiscovery()
        fun stopAllEndpoints() = inner.stopAllEndpoints()
        fun acceptConnection(endpointId: String, cb: PayloadCallback) = inner.acceptConnection(endpointId, cb)
        fun requestConnection(name: String, endpointId: String, cb: ConnectionLifecycleCallback) =
            inner.requestConnection(name, endpointId, cb)
        fun sendPayload(endpointId: String, payload: Payload) = inner.sendPayload(endpointId, payload)
    }
}
