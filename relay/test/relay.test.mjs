// End-to-end check of the relay against `wrangler dev` (RELAY_URL, default http://127.0.0.1:8799).
import assert from "node:assert/strict";

const BASE = (process.env.RELAY_URL ?? "http://127.0.0.1:8799").replace(/^http/, "ws");
const code = () => Array.from({ length: 6 }, () => "ABCDEFGHJKMNPQRSTUVWXYZ23456789"[Math.floor(Math.random() * 31)]).join("");

function connect(room, channel, role) {
  return new Promise((resolve, reject) => {
    const ws = new WebSocket(`${BASE}/v1/${room}/${channel}?role=${role}`);
    ws.binaryType = "arraybuffer";
    ws.inbox = [];
    ws.waiters = [];
    ws.closed = new Promise((r) => ws.addEventListener("close", r));
    ws.addEventListener("message", (e) => {
      const m = typeof e.data === "string" ? JSON.parse(e.data) : [...new Uint8Array(e.data)];
      const w = ws.waiters.shift();
      if (w) w(m); else ws.inbox.push(m);
    });
    ws.next = (ms = 3000) => ws.inbox.length ? Promise.resolve(ws.inbox.shift()) : new Promise((res, rej) => {
      const t = setTimeout(() => rej(new Error("timeout")), ms);
      ws.waiters.push((m) => { clearTimeout(t); res(m); });
    });
    ws.addEventListener("open", () => resolve(ws), { once: true });
    ws.addEventListener("error", () => reject(new Error("refused")), { once: true });
  });
}
const refused = (p) => p.then(() => false, () => true);

const room = code();
assert.ok(await refused(connect(room, "lobby", "guest")), "guest without a host is refused");

const host = await connect(room, "lobby", "host");
assert.ok(await refused(connect(room, "lobby", "host")), "second host is refused");
const hostGb = await connect(room, "gb", "host");

const guest = await connect(room, "lobby", "guest");
assert.deepEqual(await host.next(), { t: "peer" });
assert.ok(await refused(connect(room, "lobby", "guest")), "a third phone is refused");

guest.send(new Uint8Array([1, 2, 3]));
assert.deepEqual(await host.next(), [1, 2, 3]);
host.send(new Uint8Array(70000).fill(7));
const big = await guest.next();
assert.equal(big.length, 70000);

const guestGb = await connect(room, "gb", "guest");
assert.deepEqual(await hostGb.next(), { t: "peer" });
guestGb.send(new Uint8Array([9]));
assert.deepEqual(await hostGb.next(), [9]);
hostGb.send(new Uint8Array([8]));
assert.deepEqual(await guestGb.next(), [8]);

// The guest leaves: the host hears about it and keeps the room.
guest.close();
await guestGb.closed;
assert.deepEqual(await host.next(), { t: "gone" });

const guest2 = await connect(room, "lobby", "guest");
assert.deepEqual(await host.next(), { t: "peer" });
host.send(JSON.stringify({ t: "close" }));
await guest2.closed;
assert.deepEqual(await host.next(), { t: "gone" });

const guest3 = await connect(room, "lobby", "guest");
assert.deepEqual(await host.next(), { t: "peer" });
// The host closes the room: everyone goes.
host.close();
await guest3.closed;
await hostGb.closed;
assert.ok(await refused(connect(room, "lobby", "guest")), "closed room is gone");

console.log("relay ok");
process.exit(0);
