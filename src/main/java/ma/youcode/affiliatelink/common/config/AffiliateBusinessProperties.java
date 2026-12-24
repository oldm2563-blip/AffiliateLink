package ma.youcode.affiliatelink.common.config;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.time.Duration;

@Validated
@ConfigurationProperties(prefix = "affiliatelink.business")
public record AffiliateBusinessProperties(
        @NotNull Duration attributionWindow,
        @NotNull Duration billableClickInterval,
        @Min(1) int postbacksPerMinute) {

    public AffiliateBusinessProperties {
        if (attributionWindow != null && (attributionWindow.isZero() || attributionWindow.isNegative())) {
            throw new IllegalArgumentException("affiliatelink.business.attribution-window must be positive");
        }
        if (billableClickInterval != null && (billableClickInterval.isZero() || billableClickInterval.isNegative())) {
            throw new IllegalArgumentException("affiliatelink.business.billable-click-interval must be positive");
        }
    }
}
