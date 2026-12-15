package com.retrohero.app.emulator

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import okio.ByteString.Companion.toByteString
import org.json.JSONObject
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket
import java.net.Socket
import java.security.SecureRandom
import java.util.concurrent.TimeUnit
import kotlin.concurrent.thread

/** Room codes and invites for linking over the internet through the relay (relay/ in the repo). */
object RelayCodes {
    /** No 0/O, 1/I/L: codes get read out loud and typed on phones. */
    const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    const val LENGTH = 6
    private val random = SecureRandom()

    fun generate(): String = buildString { repeat(LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) } }

    /** "k7q 42m", "K7Q-42M" → "K7Q42M"; null if it isn't a code. */
    fun normalize(text: String): String? {
        val raw = text.uppercase().filter { it.isLetterOrDigit() }
        return raw.takeIf { it.length == LENGTH && it.all { c -> c in ALPHABET } }
    }

    fun pretty(code: String) = code.take(3) + "-" + code.drop(3)

    /** "https://x.workers.dev/" or "x.workers.dev" → "https://x.workers.dev"; null if it isn't an address. */
    fun normalizeRelay(text: String): String? {
        var t = text.trim().trimEnd('/', '.', ',', ')')
        if (t.isEmpty() || t.any { it.isWhitespace() }) return null
        if (!t.startsWith("http://") && !t.startsWith("https://")) t = "https://$t"
        val host = t.substringAfter("://").substringBefore('/').substringBefore('?').substringBefore(':')
        if (!host.contains('.') && host != "localhost") return null
        return t
    }

    fun invite(code: String, relay: String, game: String): String =
        "Join my RetroHero link room${if (game.isNotBlank()) " ($game)" else ""}.\n" +
            "Wireless → Play over the internet, then enter:\n" +
            "Code: ${pretty(code)}\nRelay: $relay"

    /** Pulls the code and relay out of a pasted invite (or just a typed code). */
    fun parseInvite(text: String): Pair<String?, String?> {
        val relay = Regex("""https?://\S+""").find(text)?.value?.let(::normalizeRelay)
        val withoutUrl = relay?.let { text.replace(Regex("""https?://\S+"""), " ") } ?: text
        val labelled = Regex("""(?i)code\s*:?\s*([A-Za-z0-9]{3}[\s-]?[A-Za-z0-9]{3})""").find(withoutUrl)?.groupValues?.get(1)
        val code = labelled?.let(::normalize)
            ?: normalize(withoutUrl)
            ?: Regex("""\b[A-Za-z0-9]{3}-[A-Za-z0-9]{3}\b""").findAll(withoutUrl).firstNotNullOfOrNull { normalize(it.value) }
        return code to relay
    }

    /** WebSocket address of one channel of a room. Keeps a ?key=… the relay address carries. */
    fun channelUrl(relay: String, code: String, channel: String, role: String): String {
        val base = relay.substringBefore('?').trimEnd('/')
        val query = relay.substringAfter('?', "")
        return "$base/v1/$code/$channel?role=$role" + if (query.isNotBlank()) "&$query" else ""
    }
}

/**
 * One channel of a relay room, piped to a socket on this phone (loopback), so the link code that
 * runs over Wi-Fi runs unchanged over the internet.
 *
 * Host: when a guest arrives the relay says "peer" and this connects to [targetPort] here (the
 * lobby's room or Gambatte's link server). Guest: [splice] hands over the local connection.
 */
class RelayChannel(
    private val client: OkHttpClient,
    private val url: String,
    private val host: Boolean,
    private val targetPort: Int = 0,
    private val onClosed: () -> Unit = {},
) {
    sealed interface Opened {
        data object Ok : Opened
        /** No host with that code (guest), or the code is taken (host). */
        data class Refused(val status: Int) : Opened
        data class Failed(val message: String) : Opened
    }

    private val lock = Object()
    private var ws: WebSocket? = null
    private var local: Socket? = null
    private val pending = ArrayDeque<ByteArray>()
    @Volatile private var closed = false
    @Volatile private var wasOpen = false

    suspend fun open(timeoutMs: Long = 12_000): Opened {
        val result = CompletableDeferred<Opened>()
        val socket = client.newWebSocket(
            Request.Builder().url(url).build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    wasOpen = true
                    result.complete(Opened.Ok)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    val t = runCatching { JSONObject(text).optString("t") }.getOrNull()
                    when (t) {
                        "peer" -> if (host) connectLocal()
                        "gone" -> dropLocal()
                    }
                }

                override fun onMessage(webSocket: WebSocket, bytes: ByteString) = deliver(bytes.toByteArray())

                override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                    webSocket.close(1000, null)
                    shutdown()
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) = shutdown()

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    val status = response?.code
                    if (!result.isCompleted) {
                        result.complete(
                            if (status == 404 || status == 409) Opened.Refused(status)
                            else Opened.Failed(status?.let { "the relay answered $it" } ?: (t.message ?: "no connection")),
                        )
                    }
                    shutdown()
                }
            },
        )
        ws = socket
        val opened = withTimeoutOrNull(timeoutMs) { result.await() } ?: Opened.Failed("the relay didn't answer")
        if (opened != Opened.Ok) { closed = true; socket.cancel() }
        return opened
    }

    /** Guest: pipe [socket] (a connection from this phone's link code) through the relay. */
    fun splice(socket: Socket) {
        synchronized(lock) {
            if (closed) { runCatching { socket.close() }; return }
            local = socket
        }
        pump(socket)
    }

    /** Guest: accepts one local connection on [listener] in the background and splices it. */
    fun spliceNext(listener: ServerSocket) {
        thread(name = "relay-accept", isDaemon = true) {
            val s = runCatching { listener.accept() }.getOrNull()
            runCatching { listener.close() }
            if (s != null) { runCatching { s.tcpNoDelay = true }; splice(s) }
        }
    }

    fun close() {
        closed = true
        runCatching { ws?.close(1000, "leaving") }
        dropLocal()
    }

    private fun connectLocal() {
        thread(name = "relay-connect", isDaemon = true) {
            val s = Socket()
            val ok = runCatching {
                s.tcpNoDelay = true
                s.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), targetPort), 3000)
            }.isSuccess
            if (!ok) { runCatching { s.close() }; ws?.send("""{"t":"close"}"""); return@thread }
            synchronized(lock) {
                if (closed) { runCatching { s.close() }; return@thread }
                runCatching { local?.close() }
                local = s
                val out = s.getOutputStream()
                while (pending.isNotEmpty()) runCatching { out.write(pending.removeFirst()) }
                runCatching { out.flush() }
            }
            pump(s)
        }
    }

    private fun deliver(data: ByteArray) {
        synchronized(lock) {
            val s = local
            if (s == null) {
                if (host && pending.sumOf { it.size } < 1 shl 20) pending.addLast(data)
                return
            }
            runCatching { s.getOutputStream().apply { write(data); flush() } }.onFailure { dropLocal() }
        }
    }

    /** Local → relay, until the local side closes. */
    private fun pump(s: Socket) {
        thread(name = "relay-pump", isDaemon = true) {
            val buf = ByteArray(16 * 1024)
            val input = runCatching { s.getInputStream() }.getOrNull()
            while (input != null) {
                val n = runCatching { input.read(buf) }.getOrDefault(-1)
                if (n < 0) break
                ws?.send(buf.toByteString(0, n))
            }
            val stillMine = synchronized(lock) { (local === s).also { if (it) local = null } }
            runCatching { s.close() }
            if (stillMine && !closed) {
                // Host: our link code dropped this guest; tell the relay. Guest: we're done.
                if (host) ws?.send("""{"t":"close"}""") else close()
            }
        }
    }

    private fun dropLocal() {
        synchronized(lock) {
            runCatching { local?.close() }
            local = null
            pending.clear()
        }
    }

    private fun shutdown() {
        val first = !closed
        closed = true
        dropLocal()
        if (first && wasOpen) onClosed()
    }

    companion object {
        fun httpClient(): OkHttpClient = OkHttpClient.Builder()
            .pingInterval(15, TimeUnit.SECONDS)
            .readTimeout(0, TimeUnit.MILLISECONDS)
            .connectTimeout(10, TimeUnit.SECONDS)
            .build()
    }
}
