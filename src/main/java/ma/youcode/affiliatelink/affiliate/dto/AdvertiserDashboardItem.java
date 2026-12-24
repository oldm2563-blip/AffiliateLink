package ma.youcode.affiliatelink.affiliate.dto;

import java.math.BigDecimal;
import java.util.List;

public record AdvertiserDashboardItem(Long campaignId, String campaignName, String status,
                                      long clicks, long billableClicks, long nonBillableClicks,
                                      long conversions, BigDecimal pendingEarnings,
                                      BigDecimal validatedEarnings, BigDecimal totalEarnings,
                                      BigDecimal campaignBudget, BigDecimal remainingBudget,
                                      List<CommissionSummary> refusedCommissions) {}
