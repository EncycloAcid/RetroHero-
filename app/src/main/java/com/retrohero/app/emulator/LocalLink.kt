package com.retrohero.app.emulator

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.ServerSocket
import java.net.Socket
import kotlin.coroutines.resume

/** A room another phone opened, as seen in the nearby list. */
data class LinkRoom(val key: String, val player: String, val game: String, val family: String, val host: String, val port: Int)

sealed interface LinkState {
    data object Idle : LinkState
    /**
     * This phone opened a room and waits for a friend. [address] is the manual-join address on
     * Wi-Fi; [code] the internet room code when the room is open through the relay.
     */
    data class Hosting(val address: String?, val code: String? = null, val relay: String? = null) : LinkState
    data object Searching : LinkState
    data class Connecting(val player: String) : LinkState
    data class Linked(val player: String, val game: String, val host: Boolean, val online: Boolean = false) : LinkState
    data class Failed(val message: String) : LinkState
}

/** What the session needs from the running emulator; NativeBridge in the app, a fake in tests. */
interface LinkCore {
    fun setOption(key: String, value: String)
    /** GBA: the core takes over the connected socket. */
    fun attach(socket: Socket, host: Boolean)
    fun detach()
    /** 0 idle, 1 connected, 2 lost. */
    fun status(): Int
    fun lock(on: Boolean)
}

object NativeLinkCore : LinkCore {
    override fun setOption(key: String, value: String) = NativeBridge.setOption(key, value)
    override fun attach(socket: Socket, host: Boolean) {
        // The core gets its own copy of the descriptor; the Java socket stays open (and is closed
        // on leave) so closing it here can't cut the connection under the core.
        val fd = ParcelFileDescriptor.fromSocket(socket).detachFd()
        NativeBridge.linkAttach(fd, host)
    }
    override fun detach() = NativeBridge.linkDetach()
    override fun status(): Int = NativeBridge.linkStatus().firstOrNull() ?: 0
    override fun lock(on: Boolean) = NativeBridge.setLinkLock(on)
}

/**
 * One wireless link session for the running game. Rooms are advertised and found with Android's
 * network service discovery (mDNS), so phones on the same Wi-Fi, or one phone on the other's
 * hotspot, see each other without typing anything.
 */
class LocalLink(
    private val context: Context?,
    private val scope: CoroutineScope,
    val family: LinkFamily,
    private val player: String,
    private val game: String,
    private val core: LinkCore = NativeLinkCore,
    private val http: () -> okhttp3.OkHttpClient = { RelayChannel.httpClient() },
) {
    private val _state = MutableStateFlow<LinkState>(LinkState.Idle)
    val state: StateFlow<LinkState> = _state
    private val _rooms = MutableStateFlow<List<LinkRoom>>(emptyList())
    val rooms: StateFlow<List<LinkRoom>> = _rooms

    private val nsd: NsdManager? = context?.getSystemService(NsdManager::class.java)
    private var server: ServerSocket? = null
    private var peer: Socket? = null
    private var registration: NsdManager.RegistrationListener? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private var multicast: WifiManager.MulticastLock? = null
    private var job: Job? = null
    private var watchJob: Job? = null
    private val resolveLock = Mutex()
    private var ownServiceName: String? = null
    /** Relay channels of an internet session (lobby, and Gambatte's for Game Boy). */
    private val relays = java.util.concurrent.CopyOnWriteArrayList<RelayChannel>()
    private var online = false

    val isLinked: Boolean get() = _state.value is LinkState.Linked
    /** The open room's lobby port (0 when not hosting). */
    val roomPort: Int get() = server?.localPort ?: 0

    // ---- Hosting -----------------------------------------------------------------------------

    fun host() {
        leave()
        job = scope.launch(Dispatchers.IO) {
            val srv = runCatching { ServerSocket(0) }.getOrElse {
                _state.value = LinkState.Failed("Couldn't open a room: ${it.message}"); return@launch
            }
            server = srv
            val gbPort = if (family == LinkFamily.GB) LinkProtocol.GB_PORTS.random() else 0
            if (family == LinkFamily.GB) {
                // Gambatte starts listening on its next frame, so a guest can connect right away.
                LinkProtocol.gambatteServer(gbPort).forEach { (k, v) -> core.setOption(k, v) }
                core.lock(true)
            }
            val ip = localIpv4()
            _state.value = LinkState.Hosting(ip?.let { "$it:${srv.localPort}" })
            register(srv.localPort)
            acceptGuests(srv, gbPort)
        }
    }

    /**
     * Opens a room on the internet relay at [relay]: friends anywhere join with the room code.
     * The room itself is the same as on Wi-Fi, only reached through the relay on this phone.
     */
    fun hostOnline(relay: String) {
        leave()
        online = true
        job = scope.launch(Dispatchers.IO) {
            val srv = runCatching { ServerSocket(0, 4, InetAddress.getLoopbackAddress()) }.getOrElse {
                _state.value = LinkState.Failed("Couldn't open a room: ${it.message}"); return@launch
            }
            server = srv
            _state.value = LinkState.Connecting("the relay")
            val client = http()
            var code: String? = null
            for (attempt in 0 until 5) {
                val tryCode = RelayCodes.generate()
                val lobby = RelayChannel(client, RelayCodes.channelUrl(relay, tryCode, "lobby", "host"), true, srv.localPort) { relayLost() }
                when (val r = lobby.open()) {
                    RelayChannel.Opened.Ok -> { relays += lobby; code = tryCode }
                    is RelayChannel.Opened.Refused -> continue
                    is RelayChannel.Opened.Failed -> {
                        teardown(); _state.value = LinkState.Failed("Couldn't reach the relay (${r.message}). Check the relay address and your connection.")
                        return@launch
                    }
                }
                break
            }
            if (code == null) { teardown(); _state.value = LinkState.Failed("Couldn't get a room code. Try again."); return@launch }
            val gbPort = if (family == LinkFamily.GB) LinkProtocol.GB_PORTS.random() else 0
            if (family == LinkFamily.GB) {
                val gb = RelayChannel(client, RelayCodes.channelUrl(relay, code, "gb", "host"), true, gbPort) { relayLost() }
                if (gb.open() != RelayChannel.Opened.Ok) {
                    teardown(); _state.value = LinkState.Failed("Couldn't reach the relay. Try again."); return@launch
                }
                relays += gb
                LinkProtocol.gambatteServer(gbPort).forEach { (k, v) -> core.setOption(k, v) }
                core.lock(true)
            }
            _state.value = LinkState.Hosting(null, code, relay)
            acceptGuests(srv, gbPort)
        }
    }

    private fun relayLost() {
        if (!online) return
        val s = _state.value
        if (s is LinkState.Hosting || s is LinkState.Linked || s is LinkState.Connecting) {
            scope.launch(Dispatchers.IO) {
                if (_state.value is LinkState.Failed || _state.value is LinkState.Idle) return@launch
                job?.cancel(); watchJob?.cancel()
                val wasLinked = _state.value as? LinkState.Linked
                teardown()
                _state.value = LinkState.Failed(
                    if (wasLinked != null) "${wasLinked.player} left the link, or the internet connection dropped"
                    else "Lost the connection to the relay",
                )
            }
        }
    }

    private suspend fun acceptGuests(srv: ServerSocket, gbPort: Int) {
        kotlinx.coroutines.coroutineScope {
            while (isActive) {
                val sock = runCatching { srv.accept() }.getOrNull() ?: break
                runCatching { sock.tcpNoDelay = true; sock.soTimeout = 8000 }
                val hello = runCatching { LinkProtocol.readLine(sock.getInputStream())?.let(LinkProtocol::decodeHello) }.getOrNull()
                val reply = LinkProtocol.answer(family, player, game, gbPort, hello)
                runCatching { LinkProtocol.writeLine(sock.getOutputStream(), LinkProtocol.encode(reply)) }
                if (!reply.ok || hello == null) { runCatching { sock.close() }; continue }
                runCatching { sock.soTimeout = 0 }
                unregister()
                runCatching { srv.close() }
                server = null
                linked(sock, hello.player, hello.game, host = true)
                break
            }
        }
    }

    // ---- Finding rooms -----------------------------------------------------------------------

    fun search() {
        leave()
        _rooms.value = emptyList()
        _state.value = LinkState.Searching
        val manager = nsd ?: return
        acquireMulticast()
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {}
            override fun onDiscoveryStopped(serviceType: String) {}
            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                _state.value = LinkState.Failed("Couldn't search for nearby rooms (error $errorCode)")
            }
            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
            override fun onServiceFound(info: NsdServiceInfo) {
                if (info.serviceName == ownServiceName) return
                scope.launch(Dispatchers.IO) { resolve(info)?.let { room -> addRoom(room) } }
            }
            override fun onServiceLost(info: NsdServiceInfo) {
                _rooms.update { list -> list.filterNot { it.key == info.serviceName } }
            }
        }
        discovery = listener
        runCatching { manager.discoverServices(LinkProtocol.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener) }
            .onFailure { _state.value = LinkState.Failed("Nearby search isn't available on this phone") }
    }

    private fun addRoom(room: LinkRoom) {
        _rooms.update { list -> (list.filterNot { it.key == room.key } + room).sortedBy { it.player.lowercase() } }
    }

    @Suppress("DEPRECATION")
    private suspend fun resolve(info: NsdServiceInfo): LinkRoom? = resolveLock.withLock {
        val manager = nsd ?: return null
        // Older Android resolves one service at a time, hence the lock.
        val resolved = withTimeoutOrNull(6000) {
            suspendCancellableCoroutine<NsdServiceInfo?> { cont ->
                runCatching {
                    manager.resolveService(info, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(si: NsdServiceInfo, errorCode: Int) { if (cont.isActive) cont.resume(null) }
                        override fun onServiceResolved(si: NsdServiceInfo) { if (cont.isActive) cont.resume(si) }
                    })
                }.onFailure { if (cont.isActive) cont.resume(null) }
            }
        } ?: return null
        val attrs = resolved.attributes.mapValues { (_, v) -> v?.toString(Charsets.UTF_8).orEmpty() }
        val address: InetAddress = (
            if (Build.VERSION.SDK_INT >= 34) resolved.hostAddresses.firstOrNull { it is Inet4Address } ?: resolved.hostAddresses.firstOrNull()
            else resolved.host
        ) ?: return null
        return LinkRoom(
            key = info.serviceName,
            player = attrs["player"].orEmpty().ifBlank { info.serviceName },
            game = attrs["game"].orEmpty(),
            family = attrs["family"].orEmpty(),
            host = address.hostAddress ?: return null,
            port = resolved.port,
        )
    }

    // ---- Joining -----------------------------------------------------------------------------

    fun join(room: LinkRoom) = joinAddress(room.host, room.port, room.player)

    fun joinAddress(host: String, port: Int, label: String = host) {
        stopDiscovery()
        job?.cancel()
        _state.value = LinkState.Connecting(label)
        job = scope.launch(Dispatchers.IO) { handshake(host, port, label) }
    }

    /** Joins a friend's internet room by its code, through the relay at [relay]. */
    fun joinOnline(relay: String, code: String) {
        leave()
        online = true
        val label = "room ${RelayCodes.pretty(code)}"
        _state.value = LinkState.Connecting(label)
        job = scope.launch(Dispatchers.IO) {
            val listener = runCatching { ServerSocket(0, 1, InetAddress.getLoopbackAddress()) }.getOrElse {
                _state.value = LinkState.Failed("Couldn't start linking: ${it.message}"); return@launch
            }
            val lobby = RelayChannel(http(), RelayCodes.channelUrl(relay, code, "lobby", "guest"), false) { relayLost() }
            when (val r = lobby.open()) {
                RelayChannel.Opened.Ok -> relays += lobby
                is RelayChannel.Opened.Refused -> {
                    runCatching { listener.close() }; teardown()
                    _state.value = LinkState.Failed(
                        if (r.status == 409) "That room already has two players"
                        else "No room with code ${RelayCodes.pretty(code)}. Check the code, and that your friend's room is still open.",
                    )
                    return@launch
                }
                is RelayChannel.Opened.Failed -> {
                    runCatching { listener.close() }; teardown()
                    _state.value = LinkState.Failed("Couldn't reach the relay (${r.message}). Check the relay address and your connection.")
                    return@launch
                }
            }
            lobby.spliceNext(listener)
            handshake("127.0.0.1", listener.localPort, label, relay, code)
        }
    }

    private suspend fun handshake(host: String, port: Int, label: String, relay: String? = null, code: String? = null) {
        run {
            val sock = Socket()
            val reply = runCatching {
                sock.tcpNoDelay = true
                sock.connect(InetSocketAddress(host, port), 5000)
                sock.soTimeout = 8000
                LinkProtocol.writeLine(sock.getOutputStream(), LinkProtocol.encode(LinkProtocol.Hello(family.id, player, game)))
                LinkProtocol.readLine(sock.getInputStream())?.let(LinkProtocol::decodeReply)
            }.getOrNull()
            when {
                reply == null -> {
                    runCatching { sock.close() }
                    if (relay != null) teardown()
                    _state.value = LinkState.Failed(
                        if (relay != null) "Couldn't link with $label. Ask your friend to open a new room and try again."
                        else "Couldn't reach $label. Make sure both phones are on the same Wi-Fi or hotspot.",
                    )
                }
                !reply.ok -> {
                    runCatching { sock.close() }
                    if (relay != null) teardown()
                    _state.value = LinkState.Failed(reply.reason.ifBlank { "$label turned the link down" })
                }
                else -> {
                    runCatching { sock.soTimeout = 0 }
                    if (family == LinkFamily.GB && relay != null && code != null) {
                        // Gambatte connects to a port here, which the relay carries to the host's Gambatte.
                        val bridge = LinkProtocol.GB_PORTS.shuffled().firstNotNullOfOrNull { p ->
                            runCatching { ServerSocket(p, 1, InetAddress.getLoopbackAddress()) }.getOrNull()
                        }
                        val gb = RelayChannel(http(), RelayCodes.channelUrl(relay, code, "gb", "guest"), false) { relayLost() }
                        if (bridge == null || gb.open() != RelayChannel.Opened.Ok) {
                            runCatching { bridge?.close() }; runCatching { sock.close() }; teardown()
                            _state.value = LinkState.Failed("Couldn't set up the Game Boy link through the relay")
                            return
                        }
                        relays += gb
                        gb.spliceNext(bridge)
                        core.lock(true)
                        delay(300)
                        LinkProtocol.gambatteClient("127.0.0.1", bridge.localPort)!!.forEach { (k, v) -> core.setOption(k, v) }
                    } else if (family == LinkFamily.GB) {
                        val ip = (sock.inetAddress as? Inet4Address)?.hostAddress ?: host
                        val opts = LinkProtocol.gambatteClient(ip, reply.gbPort)
                        if (opts == null) {
                            runCatching { sock.close() }
                            _state.value = LinkState.Failed("Game Boy linking needs an IPv4 Wi-Fi address")
                            return
                        }
                        core.lock(true)
                        // Give the host's Gambatte a moment to open its port; it retries if not.
                        delay(600)
                        opts.forEach { (k, v) -> core.setOption(k, v) }
                    }
                    linked(sock, reply.player, reply.game, host = false)
                }
            }
        }
    }

    // ---- Linked ------------------------------------------------------------------------------

    private fun linked(sock: Socket, otherPlayer: String, otherGame: String, host: Boolean) {
        peer = sock
        if (family.usesNetpacket) {
            if (family == LinkFamily.GBA) LinkProtocol.gpspLink.forEach { (k, v) -> core.setOption(k, v) }
            core.lock(true)
            core.attach(sock, host)
        }
        _state.value = LinkState.Linked(otherPlayer.ifBlank { "Friend" }, otherGame, host, online)
        watchJob = scope.launch(Dispatchers.IO) {
            if (family.usesNetpacket) {
                // The core owns the connection; watch its status.
                delay(1500)
                while (isActive && core.status() != 2) delay(500)
            } else {
                // The lobby socket stays open as a "still here" line; it ends when either side leaves.
                runCatching { while (sock.getInputStream().read() >= 0) Unit }
            }
            if (isActive && _state.value is LinkState.Linked) {
                teardown()
                _state.value = LinkState.Failed("${otherPlayer.ifBlank { "Your friend" }} left the link")
            }
        }
    }

    /** Ends hosting, searching or the link, and puts the emulator back to normal. */
    fun leave() {
        job?.cancel()
        job = null
        watchJob?.cancel()
        watchJob = null
        teardown()
        online = false
        _state.value = LinkState.Idle
        _rooms.value = emptyList()
    }

    private fun teardown() {
        stopDiscovery()
        unregister()
        runCatching { server?.close() }
        server = null
        if (family.usesNetpacket) core.detach()
        else LinkProtocol.gambatteOff.forEach { (k, v) -> core.setOption(k, v) }
        core.lock(false)
        runCatching { peer?.close() }
        peer = null
        val open = relays.toList()
        relays.clear()
        open.forEach { it.close() }
    }

    fun clearError() {
        if (_state.value is LinkState.Failed) _state.value = LinkState.Idle
    }

    // ---- NSD plumbing ------------------------------------------------------------------------

    private fun register(port: Int) {
        val manager = nsd ?: return
        val info = NsdServiceInfo().apply {
            serviceName = "RetroHero ${player.take(30)}"
            serviceType = LinkProtocol.SERVICE_TYPE
            setPort(port)
            setAttribute("v", LinkProtocol.VERSION.toString())
            setAttribute("family", family.id)
            setAttribute("player", player.take(40))
            setAttribute("game", game.take(60))
        }
        val listener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(si: NsdServiceInfo) { ownServiceName = si.serviceName }
            override fun onRegistrationFailed(si: NsdServiceInfo, errorCode: Int) {}
            override fun onServiceUnregistered(si: NsdServiceInfo) {}
            override fun onUnregistrationFailed(si: NsdServiceInfo, errorCode: Int) {}
        }
        registration = listener
        acquireMulticast()
        runCatching { manager.registerService(info, NsdManager.PROTOCOL_DNS_SD, listener) }
    }

    private fun unregister() {
        registration?.let { l -> runCatching { nsd?.unregisterService(l) } }
        registration = null
        ownServiceName = null
        releaseMulticast()
    }

    private fun stopDiscovery() {
        discovery?.let { l -> runCatching { nsd?.stopServiceDiscovery(l) } }
        discovery = null
        releaseMulticast()
    }

    private fun acquireMulticast() {
        val ctx = context ?: return
        if (multicast != null) return
        multicast = runCatching {
            ctx.applicationContext.getSystemService(WifiManager::class.java)
                ?.createMulticastLock("RetroHeroLink")?.apply { setReferenceCounted(false); acquire() }
        }.getOrNull()
    }

    private fun releaseMulticast() {
        if (registration != null || discovery != null) return
        runCatching { multicast?.release() }
        multicast = null
    }

    companion object {
        /** This phone's Wi-Fi or hotspot address, shown so a friend can join by hand. */
        fun localIpv4(): String? = runCatching {
            NetworkInterface.getNetworkInterfaces().toList()
                .filter { it.isUp && !it.isLoopback }
                .sortedBy { n -> if (n.name.startsWith("wlan") || n.name.startsWith("ap") || n.name.startsWith("swlan")) 0 else 1 }
                .flatMap { it.inetAddresses.toList() }
                .firstOrNull { it is Inet4Address && it.isSiteLocalAddress }
                ?.hostAddress
        }.getOrNull()
    }
}
