package ma.youcode.affiliatelink.affiliate.event;

import java.math.BigDecimal;

public record CampaignBudgetExhausted(Long campaignId, BigDecimal remainingBudget) {}
