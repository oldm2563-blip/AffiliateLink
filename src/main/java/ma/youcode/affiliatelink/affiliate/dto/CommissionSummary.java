package ma.youcode.affiliatelink.affiliate.dto;

import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import java.math.BigDecimal;

public record CommissionSummary(Long commissionId, Long conversionId, String orderNumber,
                                BigDecimal amount, CommissionStatus status, String refusalReason) {}
