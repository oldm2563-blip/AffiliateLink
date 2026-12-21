package ma.youcode.affiliatelink.affiliate.controller;

import ma.youcode.affiliatelink.affiliate.service.AdvertiserPostbackRateLimiter;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PostbackRateLimitInterceptorTest {
    @AfterEach
    void clearSecurityContext() { SecurityContextHolder.clearContext(); }

    @Test
    void rejectsTheSixthRequestWithRetryAfterAndProblemDetail() throws Exception {
        var limiter = new AdvertiserPostbackRateLimiter(5);
        var registry = new SimpleMeterRegistry();
        var metrics = new AffiliateMetrics(registry);
        var interceptor = new PostbackRateLimitInterceptor(limiter, metrics);
        var user = new CurrentUser(1L, 42L, "ADVERTISER");
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                user, "token", List.of(new SimpleGrantedAuthority("ROLE_ADVERTISER"))));

        for (int i = 0; i < 5; i++) {
            assertThat(interceptor.preHandle(request(), new MockHttpServletResponse(), new Object())).isTrue();
        }
        MockHttpServletResponse response = new MockHttpServletResponse();

        assertThat(interceptor.preHandle(request(), response, new Object())).isFalse();
        assertThat(response.getStatus()).isEqualTo(429);
        assertThat(response.getHeader("Retry-After")).isEqualTo("60");
        assertThat(response.getContentType()).startsWith("application/problem+json");
        assertThat(response.getContentAsString()).contains("\"status\":429", "Too Many Requests");
        assertThat(registry.get(AffiliateMetrics.POSTBACKS_LIMITES).counter().count()).isEqualTo(1.0);
    }

    private MockHttpServletRequest request() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/affiliate/postbacks");
        request.setRequestURI("/api/affiliate/postbacks");
        return request;
    }
}
