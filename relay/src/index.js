// RetroHero link relay.
//
// Two phones meet in a room named by a 6-character code. Each room has channels: "lobby" carries
// RetroHero's handshake and then the link data (GBA, DS), and "gb" carries Gambatte's own Game Boy
// link connection. On each channel the host's socket and the guest's socket are piped together;
// the relay never looks inside the bytes.
//
//   GET /v1/<CODE>/<channel>?role=host|guest   (WebSocket upgrade)
//
// The host opens the lobby first. A guest is refused (404) while there's no host. A second host or
// guest on the same channel is refused (409), so a code only ever links two phones.
// Text frames are control messages: the relay tells the host {"t":"peer"} when a guest arrives and
// {"t":"gone"} when it leaves; the host may send {"t":"close"} to turn a guest away.

import { DurableObject } from "cloudflare:workers";

const CODE = /^[ABCDEFGHJKMNPQRSTUVWXYZ23456789]{6}$/;
const CHANNELS = new Set(["lobby", "gb"]);
const text = (body, status) => new Response(body + "\n", { status, headers: { "content-type": "text/plain" } });

export default {
  async fetch(request, env) {
    const url = new URL(request.url);
    if (url.pathname === "/" || url.pathname === "/v1") return text("RetroHero link relay is running.", 200);
    const m = url.pathname.match(/^\/v1\/([^/]+)\/([^/]+)$/);
    if (!m) return text("Not found", 404);
    const [, code, channel] = m;
    const role = url.searchParams.get("role");
    if (!CODE.test(code) || !CHANNELS.has(channel) || (role !== "host" && role !== "guest")) return text("Bad request", 400);
    if (request.headers.get("Upgrade")?.toLowerCase() !== "websocket") return text("Expected a WebSocket", 426);
    // Optional: set a RELAY_KEY secret and put ?key=… on the relay address in the app.
    if (env.RELAY_KEY && url.searchParams.get("key") !== env.RELAY_KEY) return text("Wrong key", 403);
    const room = env.ROOMS.get(env.ROOMS.idFromName(code));
    return room.fetch(request);
  },
};

export class LinkRoom extends DurableObject {
  async fetch(request) {
    const url = new URL(request.url);
    const channel = url.pathname.split("/")[3];
    const role = url.searchParams.get("role");
    if (this.open(`${role}:${channel}`).length > 0) return text("Taken", 409);
    if (role === "host" && channel !== "lobby" && this.open("host:lobby").length === 0) return text("No room", 404);
    if (role === "guest" && this.open(`host:${channel}`).length === 0) return text("No room", 404);

    const [client, server] = Object.values(new WebSocketPair());
    // Hibernation API: the room costs nothing while both phones are quiet.
    this.ctx.acceptWebSocket(server, [`${role}:${channel}`, role]);
    server.serializeAttachment({ role, channel });
    if (role === "guest") this.tell(this.open(`host:${channel}`), { t: "peer" });
    return new Response(null, { status: 101, webSocket: client });
  }

  /** Sockets with [tag] that are still open. */
  open(tag, except) {
    return this.ctx.getWebSockets(tag).filter((ws) => ws !== except && ws.readyState === WebSocket.OPEN);
  }

  tell(sockets, message) {
    const data = JSON.stringify(message);
    for (const ws of sockets) try { ws.send(data); } catch {}
  }

  shut(sockets, reason) {
    for (const ws of sockets) try { ws.close(1000, reason); } catch {}
  }

  async webSocketMessage(ws, message) {
    const { role, channel } = ws.deserializeAttachment();
    const other = role === "host" ? "guest" : "host";
    if (typeof message === "string") {
      let msg = {};
      try { msg = JSON.parse(message); } catch {}
      if (msg.t === "close" && role === "host") {
        // The host turned the guest away: end the guest's side of the room.
        this.shut(channel === "lobby" ? this.open("guest") : this.open(`guest:${channel}`), "closed by host");
      }
      return;
    }
    for (const peer of this.open(`${other}:${channel}`, ws)) {
      try { peer.send(message); } catch {}
    }
  }

  async webSocketClose(ws) { this.left(ws); }

  async webSocketError(ws) { this.left(ws); }

  left(ws) {
    const { role, channel } = ws.deserializeAttachment();
    try { ws.close(1000, "bye"); } catch {}
    if (role === "host" && channel === "lobby") {
      // The room is closed: everyone goes.
      this.shut(this.open("host", ws).concat(this.open("guest", ws)), "room closed");
    } else if (role === "host") {
      this.shut(this.open(`guest:${channel}`, ws), "host left");
    } else if (channel === "lobby") {
      // The guest left: the host keeps the room open for someone else.
      const guests = this.open("guest", ws);
      this.shut(guests, "guest left");
      this.tell(this.open("host"), { t: "gone" });
    } else {
      this.tell(this.open(`host:${channel}`), { t: "gone" });
    }
  }
}
