package ma.youcode.affiliatelink.affiliate.dto;

import java.math.BigDecimal;
import java.util.List;

public record PublisherDashboardItem(Long participationId, Long campaignId, String affiliateCode,
                                     long clicks, long billableClicks, long nonBillableClicks,
                                     long conversions, BigDecimal pendingEarnings,
                                     BigDecimal validatedEarnings, BigDecimal totalEarnings,
                                     List<CommissionSummary> refusedCommissions) {}
