package ma.youcode.affiliatelink.affiliate.repository;

import java.math.BigDecimal;

public interface DashboardEarningsProjection {
    Long getOwnerId();
    BigDecimal getPendingAmount();
    BigDecimal getValidatedAmount();
}
