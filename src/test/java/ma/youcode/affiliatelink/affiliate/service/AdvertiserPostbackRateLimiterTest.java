package ma.youcode.affiliatelink.affiliate.service;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class AdvertiserPostbackRateLimiterTest {
    @Test
    void limitsEachAdvertiserIndependentlyAndResetsAfterOneMinute() {
        MutableClock clock = new MutableClock(Instant.parse("2026-12-16T12:00:00Z"));
        AdvertiserPostbackRateLimiter limiter = new AdvertiserPostbackRateLimiter(5, clock);

        for (int i = 0; i < 5; i++) assertThat(limiter.tryAcquire(100L)).isZero();
        assertThat(limiter.tryAcquire(100L)).isEqualTo(60);
        assertThat(limiter.tryAcquire(200L)).isZero();

        clock.advanceMillis(10_000);
        assertThat(limiter.tryAcquire(100L)).isEqualTo(50);
        clock.advanceMillis(50_000);
        assertThat(limiter.tryAcquire(100L)).isZero();
    }

    private static final class MutableClock extends Clock {
        private final AtomicLong millis;
        private MutableClock(Instant initial) { millis = new AtomicLong(initial.toEpochMilli()); }
        void advanceMillis(long delta) { millis.addAndGet(delta); }
        @Override public ZoneId getZone() { return ZoneId.of("UTC"); }
        @Override public Clock withZone(ZoneId zone) { return this; }
        @Override public Instant instant() { return Instant.ofEpochMilli(millis.get()); }
        @Override public long millis() { return millis.get(); }
    }
}
