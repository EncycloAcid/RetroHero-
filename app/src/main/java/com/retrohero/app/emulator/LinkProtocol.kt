package com.retrohero.app.emulator

import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.io.OutputStream

/**
 * Wireless link between two phones, like the DS's local wireless: one phone opens a room, the
 * other sees it in a "nearby" list and joins. Under the hood each handheld uses the link support
 * its emulator already has:
 *
 *  - Game Boy / Game Boy Color: Gambatte's network Game Link. The host's Gambatte listens on a
 *    port, the guest's Gambatte connects to it; the lobby only tells the guest where to go.
 *  - Game Boy Advance: gpSP's link cable and wireless adapter, carried by the app (the core's
 *    netpacket interface) over the lobby's own TCP connection once the handshake is done.
 *
 * This file holds the pure parts: which family a game links in, the handshake lines, and the
 * core options for each role.
 */
enum class LinkFamily(
    val id: String,
    val label: String,
    val coreId: String,
    val coreName: String,
    /** The core sends its own packets through the app (libretro netpacket) rather than its own socket. */
    val usesNetpacket: Boolean,
    /** Where to go in a game once linked. */
    val tip: String,
) {
    GB(
        "gb", "Game Boy & Game Boy Color", "gambatte", "Gambatte", false,
        "In Pokémon, that's the Cable Club upstairs in a Pokémon Center.",
    ),
    GBA(
        "gba", "Game Boy Advance", "gpsp", "gpSP", true,
        "In Pokémon, that's the Cable Club or the Union Room upstairs in a Pokémon Center.",
    ),
    /** Nintendo DS local wireless (DS Wireless Play), through melonDS DS's LAN multiplayer. */
    DS(
        "ds", "Nintendo DS", "melondsds", "melonDS DS", true,
        "Pick the game's DS Wireless or multiplayer mode, like the Union Room in a Pokémon Center " +
            "or Multiplayer in Mario Kart DS. One player hosts in the game, the other joins.",
    );

    companion object {
        fun forSystem(systemId: String): LinkFamily? = when (systemId) {
            "gb", "gbc" -> GB
            "gba" -> GBA
            "nds" -> DS
            else -> null
        }

        fun byId(id: String?): LinkFamily? = entries.firstOrNull { it.id == id }
    }
}

object LinkProtocol {
    const val VERSION = 1
    const val SERVICE_TYPE = "_rhlink._tcp"
    /** Gambatte offers ports 56400..56420 as option values. */
    val GB_PORTS = 56400..56420

    data class Hello(val family: String, val player: String, val game: String, val version: Int = VERSION)

    data class Reply(
        val ok: Boolean,
        val player: String = "",
        val game: String = "",
        val gbPort: Int = 0,
        val reason: String = "",
    )

    fun encode(h: Hello): String = JSONObject()
        .put("v", h.version).put("family", h.family).put("player", h.player).put("game", h.game)
        .toString()

    fun decodeHello(line: String): Hello? = runCatching {
        val o = JSONObject(line)
        Hello(o.getString("family"), o.optString("player"), o.optString("game"), o.optInt("v", 0))
    }.getOrNull()

    fun encode(r: Reply): String = JSONObject()
        .put("ok", r.ok).put("player", r.player).put("game", r.game).put("gbPort", r.gbPort).put("reason", r.reason)
        .toString()

    fun decodeReply(line: String): Reply? = runCatching {
        val o = JSONObject(line)
        Reply(o.getBoolean("ok"), o.optString("player"), o.optString("game"), o.optInt("gbPort"), o.optString("reason"))
    }.getOrNull()

    /** What the host answers a guest. */
    fun answer(hostFamily: LinkFamily, hostPlayer: String, hostGame: String, gbPort: Int, hello: Hello?): Reply = when {
        hello == null -> Reply(false, reason = "That isn't a RetroHero link request")
        hello.version != VERSION -> Reply(false, reason = "Update RetroHero on both phones to the same version")
        hello.family != hostFamily.id ->
            Reply(false, reason = "This room is for ${hostFamily.label} games")
        else -> Reply(true, hostPlayer, hostGame, gbPort)
    }

    /**
     * Reads one '\n'-terminated line a byte at a time, so nothing after it is consumed: for GBA the
     * same socket carries link packets straight after the handshake.
     */
    fun readLine(input: InputStream, max: Int = 4096): String? {
        val out = ByteArrayOutputStream()
        while (out.size() < max) {
            val b = input.read()
            if (b < 0) return null
            if (b == '\n'.code) return out.toString(Charsets.UTF_8.name())
            out.write(b)
        }
        return null
    }

    fun writeLine(output: OutputStream, line: String) {
        output.write((line.replace('\n', ' ') + "\n").toByteArray(Charsets.UTF_8))
        output.flush()
    }

    // ---- Gambatte (GB/GBC) options ---------------------------------------------------------

    fun gambatteServer(port: Int): Map<String, String> = mapOf(
        "gambatte_show_gb_link_settings" to "enabled",
        "gambatte_gb_link_mode" to "Network Server",
        "gambatte_gb_link_network_port" to port.toString(),
    )

    /** The server address goes in as 12 single-digit options, three per octet. */
    fun gambatteClient(ipv4: String, port: Int): Map<String, String>? {
        val octets = ipv4.split('.').mapNotNull { it.toIntOrNull() }
        if (octets.size != 4 || octets.any { it !in 0..255 }) return null
        val digits = octets.joinToString("") { it.toString().padStart(3, '0') }
        return buildMap {
            put("gambatte_show_gb_link_settings", "enabled")
            put("gambatte_gb_link_mode", "Network Client")
            put("gambatte_gb_link_network_port", port.toString())
            digits.forEachIndexed { i, c -> put("gambatte_gb_link_network_server_ip_${i + 1}", c.toString()) }
        }
    }

    val gambatteOff: Map<String, String> = mapOf("gambatte_gb_link_mode" to "Not Connected")

    /** gpSP picks cable or wireless adapter per game (Pokémon Gen 3, Advance Wars…) on "auto". */
    val gpspLink: Map<String, String> = mapOf("gpsp_serial" to "auto")

    /** "192.168.1.23:41234" or "192.168.1.23 41234" typed by hand when the room doesn't show up. */
    fun parseAddress(text: String): Pair<String, Int>? {
        val parts = text.trim().split(':', ' ').filter { it.isNotBlank() }
        if (parts.size != 2) return null
        val port = parts[1].toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
        val host = parts[0]
        if (host.split('.').let { o -> o.size != 4 || o.any { it.toIntOrNull()?.let { n -> n in 0..255 } != true } }) return null
        return host to port
    }
}
