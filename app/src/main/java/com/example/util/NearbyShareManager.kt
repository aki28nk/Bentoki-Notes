package com.example.util

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class NearbyPeer(
    val id: String,
    val serviceName: String,
    val displayName: String,
    val host: String,
    val port: Int,
    val discoveredAtMs: Long = System.currentTimeMillis()
)

data class NearbyTransferItem(
    val title: String,
    val type: String,
    val encodedCode: String
)

data class IncomingNearbyOffer(
    val offerId: String,
    val senderName: String,
    val senderDevice: String,
    val kind: String,
    val title: String,
    val items: List<NearbyTransferItem>,
    val decision: CompletableDeferred<Boolean>
)

sealed class NearbyTransferState {
    object Idle : NearbyTransferState()
    data class Connecting(val peerName: String) : NearbyTransferState()
    data class WaitingForAccept(val peerName: String, val itemTitle: String) : NearbyTransferState()
    data class Sending(val peerName: String, val itemTitle: String, val progress: Float) : NearbyTransferState()
    data class Sent(val peerName: String, val itemTitle: String) : NearbyTransferState()
    data class Declined(val peerName: String) : NearbyTransferState()
    data class Receiving(val senderName: String, val itemTitle: String) : NearbyTransferState()
    data class Received(val senderName: String, val itemTitle: String, val itemCount: Int) : NearbyTransferState()
    data class Error(val message: String) : NearbyTransferState()
}

object NearbyProtocol {
    const val MAX_PACKET_BYTES = 2 * 1024 * 1024 // 2 MB cap per transfer

    fun writePacket(out: DataOutputStream, json: String) {
        val bytes = json.toByteArray(Charsets.UTF_8)
        require(bytes.size <= MAX_PACKET_BYTES) { "Transfer payload too large for direct nearby share." }
        out.writeInt(bytes.size)
        out.write(bytes)
        out.flush()
    }

    fun readPacket(input: DataInputStream): String {
        val size = input.readInt()
        require(size in 1..MAX_PACKET_BYTES) { "Invalid nearby packet size: $size" }
        val buf = ByteArray(size)
        input.readFully(buf)
        return String(buf, Charsets.UTF_8)
    }

    fun encodeOfferJson(
        offerId: String,
        senderName: String,
        senderDevice: String,
        kind: String,
        title: String,
        items: List<NearbyTransferItem>
    ): String {
        val root = JSONObject().apply {
            put("id", offerId)
            put("senderName", senderName.take(60))
            put("senderDevice", senderDevice.take(60))
            put("kind", kind)
            put("title", title.take(140))
            val arr = JSONArray()
            items.take(25).forEach { item ->
                arr.put(
                    JSONObject().apply {
                        put("title", item.title.take(140))
                        put("type", item.type)
                        put("code", item.encodedCode)
                    }
                )
            }
            put("items", arr)
        }
        return root.toString()
    }

    fun parseOfferJson(json: String, decision: CompletableDeferred<Boolean>): IncomingNearbyOffer {
        val obj = JSONObject(json)
        val items = mutableListOf<NearbyTransferItem>()
        obj.optJSONArray("items")?.let { arr ->
            for (i in 0 until arr.length()) {
                val itObj = arr.optJSONObject(i) ?: continue
                items.add(
                    NearbyTransferItem(
                        title = itObj.optString("title", "Shared Note"),
                        type = itObj.optString("type", "text"),
                        encodedCode = itObj.optString("code", "")
                    )
                )
            }
        }
        return IncomingNearbyOffer(
            offerId = obj.optString("id", UUID.randomUUID().toString()),
            senderName = obj.optString("senderName", "Bentoki User"),
            senderDevice = obj.optString("senderDevice", "Android Device"),
            kind = obj.optString("kind", "note"),
            title = obj.optString("title", "Shared Note"),
            items = items,
            decision = decision
        )
    }

    fun encodeServiceName(peerId: String, label: String): String {
        val cleanLabel = label.replace(Regex("[^A-Za-z0-9]"), "").ifBlank { "Device" }.take(18)
        return "BTK-${peerId.take(6)}-$cleanLabel"
    }

    fun decodePeerDisplayName(serviceName: String): String {
        val parts = serviceName.split("-")
        return if (parts.size >= 3 && parts[0] == "BTK") {
            parts.drop(2).joinToString(" ").ifBlank { "Bentoki Device" }
        } else {
            serviceName.removePrefix("BTK-").ifBlank { "Bentoki Device" }
        }
    }

    fun extractPeerId(serviceName: String): String? {
        val parts = serviceName.split("-")
        return if (parts.size >= 2 && parts[0] == "BTK") parts[1] else null
    }
}

/**
 * Real local Wi-Fi / hotspot peer discovery & two-way AirDrop-style transfer
 * using Android NsdManager (mDNS) and direct TCP sockets.
 * Works completely offline with zero dangerous runtime permissions.
 */
class NearbyShareManager(
    context: Context,
    private val senderNameProvider: () -> String
) {
    private val appContext = context.applicationContext
    private val nsdManager = appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private val wifiManager = appContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
    private var multicastLock: WifiManager.MulticastLock? = null

    private val peerId: String = UUID.randomUUID().toString().replace("-", "").take(6).uppercase()
    private val deviceModel: String = Build.MODEL?.ifBlank { "Android" } ?: "Android"
    private val serviceType = "_bentoki._tcp."
    private var localServiceName: String = ""

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val started = AtomicBoolean(false)
    private var serverSocket: ServerSocket? = null
    private var registrationListener: NsdManager.RegistrationListener? = null
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private val resolveChannel = Channel<NsdServiceInfo>(Channel.UNLIMITED)
    private val resolveMutex = Mutex()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _peers = MutableStateFlow<List<NearbyPeer>>(emptyList())
    val peers: StateFlow<List<NearbyPeer>> = _peers.asStateFlow()

    private val _incomingOffer = MutableStateFlow<IncomingNearbyOffer?>(null)
    val incomingOffer: StateFlow<IncomingNearbyOffer?> = _incomingOffer.asStateFlow()

    private val _transferState = MutableStateFlow<NearbyTransferState>(NearbyTransferState.Idle)
    val transferState: StateFlow<NearbyTransferState> = _transferState.asStateFlow()

    private val _statusNote = MutableStateFlow("Scanning Wi-Fi for nearby Bentoki devices…")
    val statusNote: StateFlow<String> = _statusNote.asStateFlow()

    val selfDisplayName: String
        get() = senderNameProvider().ifBlank { deviceModel }

    fun start() {
        if (!started.compareAndSet(false, true)) return
        if (nsdManager == null) {
            _statusNote.value = "Nearby discovery unavailable on this device."
            return
        }

        // Acquire multicast lock so mDNS packets arrive reliably on Android Wi-Fi
        runCatching {
            multicastLock = wifiManager?.createMulticastLock("bentoki_nearby_lock")?.apply {
                setReferenceCounted(false)
                acquire()
            }
        }

        startResolveWorker()
        startServerAndRegister()
    }

    private fun startResolveWorker() {
        scope.launch {
            for (info in resolveChannel) {
                resolveMutex.withLock {
                    val done = CompletableDeferred<Unit>()
                    runCatching {
                        @Suppress("DEPRECATION")
                        nsdManager?.resolveService(info, object : NsdManager.ResolveListener {
                            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                                done.complete(Unit)
                            }

                            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                                val resolvedName = serviceInfo.serviceName ?: ""
                                val remotePeerId = NearbyProtocol.extractPeerId(resolvedName)
                                val host = serviceInfo.host?.hostAddress
                                val port = serviceInfo.port
                                if (!host.isNullOrBlank() && port > 0 && remotePeerId != peerId && resolvedName != localServiceName) {
                                    val peer = NearbyPeer(
                                        id = remotePeerId ?: resolvedName,
                                        serviceName = resolvedName,
                                        displayName = NearbyProtocol.decodePeerDisplayName(resolvedName),
                                        host = host,
                                        port = port
                                    )
                                    _peers.update { existing ->
                                        (existing.filterNot { it.id == peer.id } + peer).take(12)
                                    }
                                    _statusNote.value = "Tap a nearby device to send"
                                }
                                done.complete(Unit)
                            }
                        })
                    }.onFailure {
                        done.complete(Unit)
                    }
                    withTimeoutOrNull(4_000L) { done.await() }
                }
            }
        }
    }

    private fun startServerAndRegister() {
        scope.launch {
            val socket = runCatching { ServerSocket(0) }.getOrNull()
            if (socket == null) {
                _statusNote.value = "Could not open local transfer port. Check Wi-Fi connection."
                return@launch
            }
            serverSocket = socket
            val port = socket.localPort

            // Accept loop for real incoming AirDrop transfers
            launch {
                while (started.get() && !socket.isClosed) {
                    val client = runCatching { socket.accept() }.getOrNull() ?: break
                    launch { handleIncomingClient(client) }
                }
            }

            // Register our device on _bentoki._tcp.
            val desiredName = NearbyProtocol.encodeServiceName(peerId, selfDisplayName)
            val serviceInfo = NsdServiceInfo().apply {
                serviceName = desiredName
                serviceType = this@NearbyShareManager.serviceType
                setPort(port)
            }

            val regListener = object : NsdManager.RegistrationListener {
                override fun onServiceRegistered(info: NsdServiceInfo) {
                    localServiceName = info.serviceName ?: desiredName
                }

                override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                    _statusNote.value = "Connect to Wi-Fi or hotspot to discover nearby devices."
                }

                override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {}
                override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {}
            }
            registrationListener = regListener
            runCatching {
                nsdManager?.registerService(serviceInfo, NsdManager.PROTOCOL_DNS_SD, regListener)
            }

            // Start discovering nearby Bentoki peers
            val discListener = object : NsdManager.DiscoveryListener {
                override fun onDiscoveryStarted(regType: String) {
                    _isScanning.value = true
                    _statusNote.value = "Scanning Wi-Fi for nearby Bentoki devices…"
                }

                override fun onServiceFound(service: NsdServiceInfo) {
                    val name = service.serviceName ?: return
                    if (!name.startsWith("BTK-")) return
                    if (NearbyProtocol.extractPeerId(name) == peerId || name == localServiceName) return
                    resolveChannel.trySend(service)
                }

                override fun onServiceLost(service: NsdServiceInfo) {
                    val lostName = service.serviceName ?: return
                    val lostId = NearbyProtocol.extractPeerId(lostName) ?: lostName
                    _peers.update { list -> list.filterNot { it.id == lostId || it.serviceName == lostName } }
                    if (_peers.value.isEmpty()) {
                        _statusNote.value = "Scanning Wi-Fi for nearby Bentoki devices…"
                    }
                }

                override fun onDiscoveryStopped(serviceType: String) {
                    _isScanning.value = false
                }

                override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                    _isScanning.value = false
                    _statusNote.value = "Wi-Fi discovery unavailable. Try QR Code sharing."
                }

                override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {
                    _isScanning.value = false
                }
            }
            discoveryListener = discListener
            runCatching {
                nsdManager?.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, discListener)
            }.onFailure {
                _isScanning.value = false
                _statusNote.value = "Connect to Wi-Fi to discover nearby devices."
            }
        }
    }

    private suspend fun handleIncomingClient(client: Socket) {
        try {
            client.soTimeout = 65_000
            val input = DataInputStream(client.getInputStream())
            val output = DataOutputStream(client.getOutputStream())
            val rawJson = NearbyProtocol.readPacket(input)
            val decision = CompletableDeferred<Boolean>()
            val offer = NearbyProtocol.parseOfferJson(rawJson, decision)
            _incomingOffer.value = offer

            val accepted = withTimeoutOrNull(60_000L) { decision.await() } ?: false
            val reply = JSONObject().apply {
                put("status", if (accepted) "ACCEPTED" else "DECLINED")
                put("receiverName", selfDisplayName)
            }.toString()
            NearbyProtocol.writePacket(output, reply)
            if (_incomingOffer.value?.offerId == offer.offerId) {
                _incomingOffer.value = null
            }
        } catch (_: Exception) {
            // Peer closed connection or timed out
        } finally {
            runCatching { client.close() }
        }
    }

    fun respondToOffer(accepted: Boolean) {
        val current = _incomingOffer.value ?: return
        if (accepted) {
            _transferState.value = NearbyTransferState.Receiving(current.senderName, current.title)
        }
        current.decision.complete(accepted)
        if (!accepted) {
            _incomingOffer.value = null
        }
    }

    fun markReceivedComplete(senderName: String, title: String, itemCount: Int) {
        _transferState.value = NearbyTransferState.Received(senderName, title, itemCount)
    }

    fun sendToPeer(
        peer: NearbyPeer,
        kind: String,
        title: String,
        items: List<NearbyTransferItem>
    ) {
        scope.launch {
            _transferState.value = NearbyTransferState.Connecting(peer.displayName)
            var socket: Socket? = null
            try {
                socket = Socket()
                socket.connect(InetSocketAddress(peer.host, peer.port), 6_000)
                socket.soTimeout = 65_000

                val offerId = UUID.randomUUID().toString()
                val json = NearbyProtocol.encodeOfferJson(
                    offerId = offerId,
                    senderName = selfDisplayName,
                    senderDevice = deviceModel,
                    kind = kind,
                    title = title,
                    items = items
                )

                _transferState.value = NearbyTransferState.Sending(peer.displayName, title, 0.45f)
                val output = DataOutputStream(socket.getOutputStream())
                val input = DataInputStream(socket.getInputStream())
                NearbyProtocol.writePacket(output, json)

                _transferState.value = NearbyTransferState.WaitingForAccept(peer.displayName, title)
                val ackRaw = NearbyProtocol.readPacket(input)
                val ack = JSONObject(ackRaw)
                when (ack.optString("status")) {
                    "ACCEPTED" -> _transferState.value = NearbyTransferState.Sent(peer.displayName, title)
                    "DECLINED" -> _transferState.value = NearbyTransferState.Declined(peer.displayName)
                    else -> _transferState.value = NearbyTransferState.Error("Transfer interrupted.")
                }
            } catch (e: Exception) {
                _transferState.value = NearbyTransferState.Error(
                    "Could not reach ${peer.displayName}. Make sure both phones stay on the same Wi-Fi."
                )
            } finally {
                runCatching { socket?.close() }
            }
        }
    }

    fun resetTransferState() {
        _transferState.value = NearbyTransferState.Idle
    }

    fun stop() {
        if (!started.compareAndSet(true, false)) return
        _isScanning.value = false
        _incomingOffer.value?.decision?.complete(false)
        _incomingOffer.value = null
        resolveChannel.close()
        discoveryListener?.let { listener ->
            runCatching { nsdManager?.stopServiceDiscovery(listener) }
        }
        registrationListener?.let { listener ->
            runCatching { nsdManager?.unregisterService(listener) }
        }
        discoveryListener = null
        registrationListener = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        runCatching {
            if (multicastLock?.isHeld == true) multicastLock?.release()
        }
        multicastLock = null
        scope.cancel()
    }
}
