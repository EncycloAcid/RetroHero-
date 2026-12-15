#include "link_transport.h"

#include <android/log.h>
#include <cerrno>
#include <cstring>
#include <fcntl.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <sys/socket.h>
#include <unistd.h>

#define LOG_TAG "RetroHeroLink"
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, LOG_TAG, __VA_ARGS__)
#define LOGW(...) __android_log_print(ANDROID_LOG_WARN, LOG_TAG, __VA_ARGS__)

namespace rh {

// Frame on the wire: 4-byte little-endian payload length, then the payload.
static constexpr size_t kHeader = 4;

LinkTransport *LinkTransport::self_ = nullptr;

LinkTransport::LinkTransport() { self_ = this; }

LinkTransport::~LinkTransport() {
    if (fd_ >= 0) ::close(fd_);
    if (pendingFd_ >= 0) ::close(pendingFd_);
    if (self_ == this) self_ = nullptr;
}

void LinkTransport::setInterface(const retro_netpacket_callback *cb) {
    if (cb && cb->start && cb->receive) {
        cb_ = *cb;
        hasInterface_ = true;
    } else {
        cb_ = {};
        hasInterface_ = false;
    }
}

void LinkTransport::attach(int fd, bool host) {
    std::lock_guard<std::mutex> lk(pendingMutex_);
    if (pendingFd_ >= 0) ::close(pendingFd_);
    pendingFd_ = fd;
    pendingHost_ = host;
    pendingDetach_ = false;
}

void LinkTransport::detach() {
    std::lock_guard<std::mutex> lk(pendingMutex_);
    if (pendingFd_ >= 0) {
        ::close(pendingFd_);
        pendingFd_ = -1;
    }
    pendingDetach_ = true;
}

void LinkTransport::reset() {
    std::lock_guard<std::mutex> lk(pendingMutex_);
    if (pendingFd_ >= 0) ::close(pendingFd_);
    pendingFd_ = -1;
    pendingDetach_ = false;
    if (fd_ >= 0) ::close(fd_);
    fd_ = -1;
    started_ = false;
    in_.clear();
    out_.clear();
    status_ = Idle;
    cb_ = {};
    hasInterface_ = false;
}

void LinkTransport::closeLocked(bool notifyCore) {
    if (fd_ >= 0) {
        ::close(fd_);
        fd_ = -1;
    }
    if (started_ && notifyCore) {
        if (host_ && cb_.disconnected) cb_.disconnected(1);
        if (cb_.stop) cb_.stop();
    }
    started_ = false;
    in_.clear();
    out_.clear();
}

void LinkTransport::pump() {
    int newFd = -1;
    bool newHost = false, wantDetach = false;
    {
        std::lock_guard<std::mutex> lk(pendingMutex_);
        newFd = pendingFd_;
        newHost = pendingHost_;
        wantDetach = pendingDetach_;
        pendingFd_ = -1;
        pendingDetach_ = false;
    }
    if (wantDetach || newFd >= 0) {
        if (fd_ >= 0 || started_) {
            closeLocked(true);
            status_ = Idle;
        }
    }
    if (newFd >= 0) {
        if (!hasInterface_) {
            ::close(newFd);
            status_ = Lost;
        } else {
            int flags = fcntl(newFd, F_GETFL, 0);
            fcntl(newFd, F_SETFL, flags | O_NONBLOCK);
            int one = 1;
            setsockopt(newFd, IPPROTO_TCP, TCP_NODELAY, &one, sizeof(one));
            fd_ = newFd;
            host_ = newHost;
            bytesIn_ = 0;
            bytesOut_ = 0;
            // The host is player 0 and sees its one guest as client 1; the guest is client 1.
            cb_.start(host_ ? 0 : 1, &LinkTransport::sendFn, &LinkTransport::pollReceiveFn);
            started_ = true;
            if (host_ && cb_.connected && !cb_.connected(1)) {
                LOGW("Core refused the second player");
                closeLocked(true);
                status_ = Lost;
                return;
            }
            status_ = Connected;
            LOGI("Link session started as %s", host_ ? "host" : "guest");
        }
    }
    if (fd_ >= 0) readAvailable();
}

void LinkTransport::afterRun() {
    if (fd_ < 0) return;
    if (cb_.poll) cb_.poll();
    if (!flush()) {
        closeLocked(true);
        status_ = Lost;
    }
}

void LinkTransport::readAvailable() {
    uint8_t buf[16 * 1024];
    while (fd_ >= 0) {
        ssize_t n = ::recv(fd_, buf, sizeof(buf), 0);
        if (n > 0) {
            in_.insert(in_.end(), buf, buf + n);
            bytesIn_ += static_cast<uint64_t>(n);
            continue;
        }
        if (n == 0 || (errno != EAGAIN && errno != EWOULDBLOCK && errno != EINTR)) {
            LOGW("Link connection closed (%s)", n == 0 ? "peer left" : strerror(errno));
            closeLocked(true);
            status_ = Lost;
            return;
        }
        if (errno == EINTR) continue;
        break;
    }
    size_t pos = 0;
    while (in_.size() - pos >= kHeader) {
        const uint32_t len = static_cast<uint32_t>(in_[pos]) | (static_cast<uint32_t>(in_[pos + 1]) << 8) |
                             (static_cast<uint32_t>(in_[pos + 2]) << 16) | (static_cast<uint32_t>(in_[pos + 3]) << 24);
        if (len > kMaxPacket) {
            LOGW("Link frame too large (%u); dropping the connection", len);
            closeLocked(true);
            status_ = Lost;
            return;
        }
        if (in_.size() - pos - kHeader < len) break;
        // The peer is always the other player: the host for a guest, client 1 for the host.
        cb_.receive(in_.data() + pos + kHeader, len, host_ ? 1 : 0);
        pos += kHeader + len;
        if (fd_ < 0) return;  // the core may have stopped the session while receiving
    }
    if (pos > 0) in_.erase(in_.begin(), in_.begin() + static_cast<long>(pos));
}

bool LinkTransport::flush() {
    size_t sent = 0;
    while (sent < out_.size()) {
        ssize_t n = ::send(fd_, out_.data() + sent, out_.size() - sent, MSG_NOSIGNAL);
        if (n > 0) {
            sent += static_cast<size_t>(n);
            continue;
        }
        if (n < 0 && errno == EINTR) continue;
        if (n < 0 && (errno == EAGAIN || errno == EWOULDBLOCK)) break;  // kernel buffer full; next frame
        return false;
    }
    bytesOut_ += sent;
    out_.erase(out_.begin(), out_.begin() + static_cast<long>(sent));
    return true;
}

void RETRO_CALLCONV LinkTransport::sendFn(int flags, const void *buf, size_t len, uint16_t /*clientId*/) {
    LinkTransport *t = self_;
    if (!t || t->fd_ < 0) return;
    // Two players only, so every packet (to one client or broadcast) goes to the other phone.
    if (buf && len > 0 && len <= kMaxPacket) {
        const uint32_t l = static_cast<uint32_t>(len);
        const uint8_t hdr[kHeader] = {static_cast<uint8_t>(l), static_cast<uint8_t>(l >> 8),
                                      static_cast<uint8_t>(l >> 16), static_cast<uint8_t>(l >> 24)};
        t->out_.insert(t->out_.end(), hdr, hdr + kHeader);
        const auto *p = static_cast<const uint8_t *>(buf);
        t->out_.insert(t->out_.end(), p, p + len);
    }
    if ((flags & RETRO_NETPACKET_FLUSH_HINT) || !buf || len == 0) {
        if (!t->flush()) t->status_ = Lost;  // closed on the next pump/afterRun
    }
}

void RETRO_CALLCONV LinkTransport::pollReceiveFn() {
    if (self_ && self_->fd_ >= 0) self_->readAvailable();
}

}  // namespace rh
