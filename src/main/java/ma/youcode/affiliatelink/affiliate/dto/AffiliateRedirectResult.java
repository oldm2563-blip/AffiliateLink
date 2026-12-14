package ma.youcode.affiliatelink.affiliate.dto;

import java.math.BigDecimal;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;

public record AffiliateRedirectResult(
        String landingUrl,
        String clickId,
        boolean billable,
        Long commissionId,
        BigDecimal commissionAmount,
        CommissionStatus commissionStatus
) {
    public AffiliateRedirectResult(String landingUrl, String clickId, boolean billable) {
        this(landingUrl, clickId, billable, null, null, null);
    }
}
