package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import ma.youcode.affiliatelink.affiliate.service.AdvertiserPostbackRateLimiter;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics;
import ma.youcode.affiliatelink.security.CurrentUser;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.nio.charset.StandardCharsets;

@Component
@Slf4j
public class PostbackRateLimitInterceptor implements HandlerInterceptor {
    private final AdvertiserPostbackRateLimiter rateLimiter;
    private final AffiliateMetrics metrics;

    public PostbackRateLimitInterceptor(AdvertiserPostbackRateLimiter rateLimiter,
                                        AffiliateMetrics metrics) {
        this.rateLimiter = rateLimiter;
        this.metrics = metrics;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof CurrentUser user)
                || !"ADVERTISER".equals(user.role())) {
            return true;
        }

        long retryAfter = rateLimiter.tryAcquire(user.profileId());
        if (retryAfter == 0) return true;

        metrics.postbackLimite();
        log.warn("Postback rejected: reason=rate_limit_exceeded");

        response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
        response.setHeader("Retry-After", Long.toString(retryAfter));
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write("{\"type\":\"about:blank\",\"title\":\"Too Many Requests\","
                + "\"status\":429,\"detail\":\"Postback rate limit exceeded. "
                + "Try again after the indicated delay.\"}");
        return false;
    }

}
