package com.retrohero.app.emulator

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.net.Socket
import java.util.concurrent.ConcurrentHashMap

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WirelessLinkTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @After fun tearDown() = scope.cancel()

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

    private fun waitFor(what: String, ms: Long = 8000, cond: () -> Boolean) {
        val end = System.currentTimeMillis() + ms
        while (System.currentTimeMillis() < end) { if (cond()) return; Thread.sleep(20) }
        throw AssertionError("Timed out waiting for $what")
    }

    private fun session(family: LinkFamily, player: String, core: FakeCore) =
        LocalLink(null, scope, family, player, "$player's game", core)

    @Test fun gameBoyRoomTellsTheGuestWhereGambatteListens() {
        val hostCore = FakeCore(); val guestCore = FakeCore()
        val host = session(LinkFamily.GB, "Ash", hostCore)
        val guest = session(LinkFamily.GB, "Gary", guestCore)
        host.host()
        waitFor("room") { host.state.value is LinkState.Hosting && host.roomPort > 0 }
        assertEquals("Network Server", hostCore.options["gambatte_gb_link_mode"])
        assertTrue(hostCore.locked)
        val gbPort = hostCore.options["gambatte_gb_link_network_port"]!!

        guest.joinAddress("127.0.0.1", host.roomPort, "Ash")
        waitFor("both linked") { host.state.value is LinkState.Linked && guest.state.value is LinkState.Linked }
        waitFor("client options") { guestCore.options["gambatte_gb_link_mode"] == "Network Client" }
        assertEquals("Gary", (host.state.value as LinkState.Linked).player)
        assertEquals("Ash's game", (guest.state.value as LinkState.Linked).game)
        assertEquals(gbPort, guestCore.options["gambatte_gb_link_network_port"])
        val ip = (1..12).joinToString("") { guestCore.options["gambatte_gb_link_network_server_ip_$it"]!! }
        assertEquals("127000000001", ip)
        assertTrue(guestCore.locked)

        // The guest leaves: the host hears about it and its Gambatte goes back to unplugged.
        guest.leave()
        waitFor("host notices") { host.state.value is LinkState.Failed }
        assertEquals("Not Connected", hostCore.options["gambatte_gb_link_mode"])
        assertEquals("Not Connected", guestCore.options["gambatte_gb_link_mode"])
        assertTrue(!hostCore.locked && !guestCore.locked)
    }

    @Test fun gbaHandsTheLobbySocketToTheCoreWithNothingSwallowed() {
        val hostCore = FakeCore(); val guestCore = FakeCore()
        val host = session(LinkFamily.GBA, "May", hostCore)
        val guest = session(LinkFamily.GBA, "Brendan", guestCore)
        host.host()
        waitFor("room") { host.roomPort > 0 }
        guest.joinAddress("127.0.0.1", host.roomPort)
        waitFor("attached") { hostCore.attached != null && guestCore.attached != null }
        assertEquals(true, hostCore.attached!!.second)
        assertEquals(false, guestCore.attached!!.second)
        assertEquals("auto", hostCore.options["gpsp_serial"])

        // Link data written straight after the handshake reaches the other core's socket intact.
        hostCore.attached!!.first.getOutputStream().apply { write(byteArrayOf(4, 0, 0, 0, 1, 2, 3, 4)); flush() }
        val got = ByteArray(8)
        guestCore.attached!!.first.getInputStream().let { input -> var n = 0; while (n < 8) n += input.read(got, n, 8 - n) }
        assertEquals(listOf<Byte>(4, 0, 0, 0, 1, 2, 3, 4), got.toList())

        // The core reports the connection lost: the session ends and the core is let go.
        guestCore.status = 2
        waitFor("guest notices", 6000) { guest.state.value is LinkState.Failed }
        assertTrue(guestCore.detached > 0 && !guestCore.locked)
    }

    @Test fun dsUsesTheSameSocketHandoffWithoutGbaOptions() {
        val hostCore = FakeCore(); val guestCore = FakeCore()
        val host = session(LinkFamily.DS, "Lucas", hostCore)
        val guest = session(LinkFamily.DS, "Dawn", guestCore)
        host.host()
        waitFor("room") { host.roomPort > 0 }
        guest.joinAddress("127.0.0.1", host.roomPort)
        waitFor("attached") { hostCore.attached != null && guestCore.attached != null }
        assertEquals(true, hostCore.attached!!.second)
        assertEquals(false, guestCore.attached!!.second)
        assertTrue(hostCore.locked && guestCore.locked)
        assertNull(hostCore.options["gpsp_serial"])
        assertNull(hostCore.options["gambatte_gb_link_mode"])
        guest.leave(); host.leave()
        waitFor("released") { hostCore.detached > 0 && guestCore.detached > 0 }
    }

    @Test fun differentHandheldsAreTurnedAway() {
        val host = session(LinkFamily.GBA, "May", FakeCore())
        val guest = session(LinkFamily.GB, "Red", FakeCore())
        host.host()
        waitFor("room") { host.roomPort > 0 }
        guest.joinAddress("127.0.0.1", host.roomPort)
        waitFor("refused") { guest.state.value is LinkState.Failed }
        assertTrue((guest.state.value as LinkState.Failed).message.contains("Game Boy Advance"))
        assertTrue(host.state.value is LinkState.Hosting) // the room stays open for the right friend
        host.leave()
    }

    @Test fun protocolBits() {
        assertNull(LinkProtocol.gambatteClient("fe80::1", 56400))
        assertEquals("1", LinkProtocol.gambatteClient("10.0.0.21", 56400)!!["gambatte_gb_link_network_server_ip_12"])
        assertEquals("192.168.1.23" to 41234, LinkProtocol.parseAddress(" 192.168.1.23:41234 "))
        assertNull(LinkProtocol.parseAddress("192.168.1:41234"))
        assertNull(LinkProtocol.parseAddress("192.168.1.300:41234"))
        assertEquals(LinkFamily.GB, LinkFamily.forSystem("gbc"))
        assertNull(LinkFamily.forSystem("nes"))
        assertEquals(LinkFamily.DS, LinkFamily.forSystem("nds"))
        assertTrue(LinkFamily.DS.usesNetpacket && LinkFamily.GBA.usesNetpacket && !LinkFamily.GB.usesNetpacket)
        val hello = LinkProtocol.Hello("gba", "Brendan", "Pokémon Emerald")
        assertEquals(hello, LinkProtocol.decodeHello(LinkProtocol.encode(hello)))
        assertEquals(false, LinkProtocol.answer(LinkFamily.GBA, "May", "", 0, hello.copy(version = 0)).ok)
        assertNotNull(LinkProtocol.decodeReply(LinkProtocol.encode(LinkProtocol.Reply(true, "May", "Ruby", 0))))
    }
}
