package ma.youcode.affiliatelink.common.events;

import java.math.BigDecimal;

public record BudgetEpuise(Long campaignId, BigDecimal remainingBudget) {}
