package ma.youcode.affiliatelink.affiliate.service;

import org.springframework.beans.factory.annotation.Autowired;
import ma.youcode.affiliatelink.common.config.AffiliateBusinessProperties;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/** Fixed-window limiter with an independent one-minute window for each advertiser. */
@Component
public class AdvertiserPostbackRateLimiter {
    private static final long WINDOW_MILLIS = 60_000L;

    private final int limitPerMinute;
    private final Clock clock;
    private final ConcurrentMap<Long, Window> windows = new ConcurrentHashMap<>();

    @Autowired
    public AdvertiserPostbackRateLimiter(AffiliateBusinessProperties properties) {
        this(properties.postbacksPerMinute(), Clock.systemUTC());
    }

    public AdvertiserPostbackRateLimiter(int limitPerMinute) {
        this(limitPerMinute, Clock.systemUTC());
    }

    AdvertiserPostbackRateLimiter(int limitPerMinute, Clock clock) {
        if (limitPerMinute < 1) throw new IllegalArgumentException("Rate limit must be positive");
        this.limitPerMinute = limitPerMinute;
        this.clock = clock;
    }

    /** Returns zero when accepted, otherwise the Retry-After value in whole seconds. */
    public long tryAcquire(Long advertiserId) {
        if (advertiserId == null) throw new IllegalArgumentException("Advertiser id is required");
        long now = clock.millis();
        Window window = windows.computeIfAbsent(advertiserId, ignored -> new Window(now));
        synchronized (window) {
            if (now - window.startedAt >= WINDOW_MILLIS || now < window.startedAt) {
                window.startedAt = now;
                window.requestCount = 0;
            }
            if (window.requestCount < limitPerMinute) {
                window.requestCount++;
                return 0;
            }
            long millisecondsRemaining = WINDOW_MILLIS - (now - window.startedAt);
            return Math.max(1, (millisecondsRemaining + 999) / 1000);
        }
    }

    private static final class Window {
        private long startedAt;
        private int requestCount;

        private Window(long startedAt) { this.startedAt = startedAt; }
    }
}
