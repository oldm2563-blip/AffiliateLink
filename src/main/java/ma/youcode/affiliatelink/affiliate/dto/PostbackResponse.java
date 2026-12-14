package ma.youcode.affiliatelink.affiliate.dto;

import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import java.math.BigDecimal;

public record PostbackResponse(Long conversionId, boolean created, Long commissionId,
                               BigDecimal commissionAmount, CommissionStatus commissionStatus,
                               BigDecimal remainingBudget) {
    public PostbackResponse(Long conversionId, boolean created) {
        this(conversionId, created, null, null, null, null);
    }
}
