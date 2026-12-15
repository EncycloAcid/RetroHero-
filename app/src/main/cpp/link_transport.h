#pragma once

#include <atomic>
#include <cstddef>
#include <cstdint>
#include <mutex>
#include <vector>

#include "libretro.h"

namespace rh {

/**
 * Two-player link for cores that use RETRO_ENVIRONMENT_SET_NETPACKET_INTERFACE (gpSP's GBA
 * link cable and wireless adapter). The app's lobby connects the two phones over TCP and hands
 * the connected socket over with attach(); from then on every core packet travels as one
 * length-prefixed frame on that socket.
 *
 * Everything that calls into the core (pump, afterRun, the send/poll functions the core is
 * given) runs on the emulation thread with the core lock held. attach/detach only queue work.
 */
class LinkTransport {
public:
    enum Status { Idle = 0, Connected = 1, Lost = 2 };

    LinkTransport();
    ~LinkTransport();

    /** Stores the core's callbacks (copied: the core's struct is static, but be safe). */
    void setInterface(const retro_netpacket_callback *cb);
    bool hasInterface() const { return hasInterface_.load(); }

    /** Takes ownership of a connected TCP socket. host = this phone opened the room. */
    void attach(int fd, bool host);
    void detach();

    /** Before retro_run: starts/stops the session and delivers every packet that arrived. */
    void pump();
    /** After retro_run: the core's per-frame poll, then flush anything still queued. */
    void afterRun();
    /** Call once the core is unloaded; drops the socket without calling into the core. */
    void reset();

    bool active() const { return status_.load() == Connected; }
    int status() const { return status_.load(); }
    /** Bytes moved since attach, for the lobby's "linked" indicator. */
    uint64_t bytesIn() const { return bytesIn_.load(); }
    uint64_t bytesOut() const { return bytesOut_.load(); }

    static constexpr size_t kMaxPacket = 64 * 1024;

private:
    static void RETRO_CALLCONV sendFn(int flags, const void *buf, size_t len, uint16_t clientId);
    static void RETRO_CALLCONV pollReceiveFn();
    static LinkTransport *self_;

    void closeLocked(bool notifyCore);
    void readAvailable();
    bool flush();

    retro_netpacket_callback cb_{};
    std::atomic<bool> hasInterface_{false};

    std::mutex pendingMutex_;
    int pendingFd_ = -1;
    bool pendingHost_ = false;
    bool pendingDetach_ = false;

    int fd_ = -1;
    bool host_ = false;
    bool started_ = false;
    std::atomic<int> status_{Idle};
    std::vector<uint8_t> in_;
    std::vector<uint8_t> out_;
    std::atomic<uint64_t> bytesIn_{0}, bytesOut_{0};
};

}  // namespace rh
