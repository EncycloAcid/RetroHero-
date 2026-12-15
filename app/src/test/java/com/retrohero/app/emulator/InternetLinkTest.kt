package com.retrohero.app.emulator

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import okio.ByteString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.InetAddress
import java.net.ServerSocket
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

/**
 * Linking over the internet through the relay. Runs against a stand-in relay with the same rules
 * as relay/src/index.js; set RH_TEST_RELAY=http://127.0.0.1:8799 to run against `wrangler dev`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class InternetLinkTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var server: MockWebServer? = null
    private lateinit var relay: String

    @Before fun setUp() {
        val real = System.getenv("RH_TEST_RELAY")
        relay = real ?: MockWebServer().also { s ->
            s.dispatcher = FakeRelay()
            s.start()
            server = s
        }.url("/").toString().trimEnd('/')
    }

    @After fun tearDown() {
        scope.cancel()
        server?.shutdown()
    }

    /** The relay's pairing rules, in memory. */
    private class FakeRelay : Dispatcher() {
        private val sockets = ConcurrentHashMap<String, WebSocket>()

        override fun dispatch(request: RecordedRequest): MockResponse {
            val url = request.requestUrl!!
            val (code, channel) = url.pathSegments.let { it[1] to it[2] }
            val role = url.queryParameter("role")!!
            val key = "$code/$channel/$role"
            val other = "$code/$channel/${if (role == "host") "guest" else "host"}"
            if (sockets.containsKey(key)) return MockResponse().setResponseCode(409)
            if (role == "guest" && !sockets.containsKey(other)) return MockResponse().setResponseCode(404)
            return MockResponse().withWebSocketUpgrade(object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    sockets[key] = webSocket
                    if (role == "guest") sockets[other]?.send("""{"t":"peer"}""")
                }
                override fun onMessage(webSocket: WebSocket, bytes: ByteString) { sockets[other]?.send(bytes) }
                override fun onMessage(webSocket: WebSocket, text: String) {
                    if (role == "host" && text.contains("close")) sockets.remove(other)?.close(1000, "closed by host")
                }
                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) { webSocket.close(1000, null); gone() }
                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) = gone()
                private fun gone() {
                    if (sockets.remove(key) == null) return
                    if (role == "host" && channel == "lobby") {
                        sockets.keys.filter { it.startsWith("$code/") }.forEach { k -> sockets.remove(k)?.close(1000, "room closed") }
                    } else if (role == "host") {
                        sockets.remove(other)?.close(1000, "host left")
                    } else if (channel == "lobby") {
                        sockets.keys.filter { it.startsWith("$code/") && it.endsWith("/guest") }.forEach { k -> sockets.remove(k)?.close(1000, "guest left") }
                        sockets.keys.filter { it.startsWith("$code/") && it.endsWith("/host") }.forEach { k -> sockets[k]?.send("""{"t":"gone"}""") }
                    } else {
                        sockets[other]?.send("""{"t":"gone"}""")
                    }
                }
            })
        }
    }

    private class FakeCore : LinkCore {
        val options = ConcurrentHashMap<String, String>()
        @Volatile var locked = false
        @Volatile var attached: Pair<Socket, Boolean>? = null
        @Volatile var detached = 0
        @Volatile var status = 0
        override fun setOption(key: String, value: String) { options[key] = value }
        override fun attach(socket: Socket, host: Boolean) { attached = socket to host; status = 1 }
        override fun detach() { detached++; status = 0 }
        override fun status() = status
        override fun lock(on: Boolean) { locked = on }
    }

    private fun waitFor(what: String, ms: Long = 10_000, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) { if (cond()) return; Thread.sleep(20) }
        throw AssertionError("Timed out waiting for $what")
    }

    private fun session(family: LinkFamily, player: String, core: FakeCore) =
        LocalLink(null, scope, family, player, "$player's game", core)

    private fun readExactly(s: Socket, n: Int): ByteArray {
        val got = ByteArray(n); var r = 0
        s.soTimeout = 8000
        while (r < n) { val k = s.getInputStream().read(got, r, n - r); if (k < 0) break; r += k }
        return got.copyOf(r)
    }

    @Test fun gbaLinksThroughTheRelayByCode() {
        val hostCore = FakeCore(); val guestCore = FakeCore()
        val host = session(LinkFamily.GBA, "May", hostCore)
        val guest = session(LinkFamily.GBA, "Brendan", guestCore)
        host.hostOnline(relay)
        waitFor("room code") { (host.state.value as? LinkState.Hosting)?.code != null }
        val code = (host.state.value as LinkState.Hosting).code!!
        assertNull((host.state.value as LinkState.Hosting).address)

        guest.joinOnline(relay, code)
        waitFor("both linked") { host.state.value is LinkState.Linked && guest.state.value is LinkState.Linked }
        assertTrue((guest.state.value as LinkState.Linked).online)
        assertEquals("May", (guest.state.value as LinkState.Linked).player)
        assertEquals(true, hostCore.attached!!.second)
        assertEquals(false, guestCore.attached!!.second)

        // Link packets go both ways, big ones included.
        val packet = ByteArray(40_000) { (it % 251).toByte() }
        hostCore.attached!!.first.getOutputStream().apply { write(packet); flush() }
        assertTrue(packet.contentEquals(readExactly(guestCore.attached!!.first, packet.size)))
        guestCore.attached!!.first.getOutputStream().apply { write(byteArrayOf(5, 6, 7)); flush() }
        assertEquals(listOf<Byte>(5, 6, 7), readExactly(hostCore.attached!!.first, 3).toList())

        // The guest leaves: the host's game sees the link drop.
        guest.leave()
        waitFor("host socket closes") {
            runCatching { hostCore.attached!!.first.getInputStream().read() }.getOrDefault(-1) < 0
        }
        host.leave()
    }

    @Test fun gameBoyCarriesGambattesConnectionThroughTheRelay() {
        val hostCore = FakeCore(); val guestCore = FakeCore()
        val host = session(LinkFamily.GB, "Red", hostCore)
        val guest = session(LinkFamily.GB, "Blue", guestCore)
        host.hostOnline(relay)
        waitFor("room code") { (host.state.value as? LinkState.Hosting)?.code != null }
        // Stand in for the host's Gambatte, listening where the room told it to.
        val gbPort = hostCore.options["gambatte_gb_link_network_port"]!!.toInt()
        assertEquals("Network Server", hostCore.options["gambatte_gb_link_mode"])
        val hostGambatte = ServerSocket(gbPort, 1, InetAddress.getLoopbackAddress())

        guest.joinOnline(relay, (host.state.value as LinkState.Hosting).code!!)
        waitFor("both linked") { host.state.value is LinkState.Linked && guest.state.value is LinkState.Linked }
        waitFor("guest Gambatte pointed here") { guestCore.options["gambatte_gb_link_mode"] == "Network Client" }
        val ip = (1..12).joinToString("") { guestCore.options["gambatte_gb_link_network_server_ip_$it"]!! }
        assertEquals("127000000001", ip)

        // Stand in for the guest's Gambatte connecting to the bridge on its own phone.
        val guestGambatte = Socket(InetAddress.getLoopbackAddress(), guestCore.options["gambatte_gb_link_network_port"]!!.toInt())
        guestGambatte.getOutputStream().apply { write(byteArrayOf(0x01, 0x60)); flush() }
        hostGambatte.soTimeout = 8000
        val hostSide = hostGambatte.accept()
        assertEquals(listOf<Byte>(0x01, 0x60), readExactly(hostSide, 2).toList())
        hostSide.getOutputStream().apply { write(byteArrayOf(0x02)); flush() }
        assertEquals(listOf<Byte>(0x02), readExactly(guestGambatte, 1).toList())

        host.leave()
        waitFor("guest notices") { guest.state.value is LinkState.Failed }
        assertEquals("Not Connected", guestCore.options["gambatte_gb_link_mode"])
        listOf(guestGambatte, hostSide, hostGambatte).forEach { runCatching { it.close() } }
    }

    @Test fun aWrongCodeSaysSo() {
        val guest = session(LinkFamily.GBA, "Brendan", FakeCore())
        guest.joinOnline(relay, "ZZZ222")
        waitFor("refused") { guest.state.value is LinkState.Failed }
        assertTrue((guest.state.value as LinkState.Failed).message.contains("No room with code ZZZ-222"))
    }

    @Test fun codesAndInvites() {
        assertEquals("K7Q42M", RelayCodes.normalize("k7q-42m"))
        assertNull(RelayCodes.normalize("K7Q-40M")) // 0 isn't in the alphabet
        assertEquals(6, RelayCodes.generate().length)
        val invite = RelayCodes.invite("K7Q42M", "https://rh.example.workers.dev", "Pokémon Emerald")
        assertEquals("K7Q42M" to "https://rh.example.workers.dev", RelayCodes.parseInvite(invite))
        assertEquals("ABC234" to null, RelayCodes.parseInvite("abc 234"))
        assertEquals("https://rh.example.workers.dev", RelayCodes.normalizeRelay("rh.example.workers.dev/"))
        assertNull(RelayCodes.normalizeRelay("not a relay"))
        assertEquals(
            "https://rh.example.workers.dev/v1/K7Q42M/gb?role=guest&key=abc",
            RelayCodes.channelUrl("https://rh.example.workers.dev/?key=abc", "K7Q42M", "gb", "guest"),
        )
    }
}
