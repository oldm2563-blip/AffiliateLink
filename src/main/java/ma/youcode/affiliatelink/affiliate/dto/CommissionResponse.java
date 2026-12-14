package ma.youcode.affiliatelink.affiliate.dto;

import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import java.math.BigDecimal;

public record CommissionResponse(Long id, Long campaignId, Long clickId, Long conversionId,
                                BigDecimal amount, CommissionStatus status) {}
