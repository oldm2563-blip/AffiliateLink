package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.AdvertiserDashboardItem;
import ma.youcode.affiliatelink.affiliate.dto.CommissionSummary;
import ma.youcode.affiliatelink.affiliate.dto.PublisherDashboardItem;
import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.repository.*;
import ma.youcode.affiliatelink.offre.CampaignInfo;
import ma.youcode.affiliatelink.offre.OfferApi;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2);

    private final ParticipationRepository participationRepository;
    private final AffiliateClickRepository clickRepository;
    private final ConversionRepository conversionRepository;
    private final CommissionRepository commissionRepository;
    private final OfferApi offerApi;

    @Transactional(readOnly = true)
    public Page<PublisherDashboardItem> publisherDashboard(Long publisherId, Pageable pageable) {
        Page<Participation> page = participationRepository.findByPublisherId(publisherId, pageable);
        List<Long> ids = page.getContent().stream().map(Participation::getId).toList();
        Map<Long, DashboardCountProjection> clicks = countMap(clickRepository.countByParticipationIds(ids));
        Map<Long, Long> conversions = simpleCounts(conversionRepository.countByParticipationIds(ids));
        Map<Long, DashboardEarningsProjection> earnings = earningsMap(commissionRepository.earningsByParticipationIds(ids));
        Map<Long, List<CommissionSummary>> refused = refusedCommissions(
                commissionRepository.refusedByParticipationIds(ids),
                commission -> commission.getClick().getParticipation().getId());
        return page.map(participation -> {
            Long id = participation.getId();
            DashboardCountProjection click = clicks.get(id);
            DashboardEarningsProjection income = earnings.get(id);
            BigDecimal pending = amount(income == null ? null : income.getPendingAmount());
            BigDecimal validated = amount(income == null ? null : income.getValidatedAmount());
            return new PublisherDashboardItem(id, participation.getCampaignId(), participation.getAffiliateCode(),
                    value(click == null ? null : click.getCount()), value(click == null ? null : click.getBillableCount()),
                    value(click == null ? null : click.getNonBillableCount()), conversions.getOrDefault(id, 0L),
                    pending, validated, pending.add(validated), refused.getOrDefault(id, List.of()));
        });
    }

    @Transactional(readOnly = true)
    public Page<AdvertiserDashboardItem> advertiserDashboard(Long advertiserId, Pageable pageable) {
        Page<CampaignInfo> page = offerApi.getCampaignsForAdvertiser(advertiserId, pageable);
        List<Long> ids = page.getContent().stream().map(CampaignInfo::id).toList();
        Map<Long, DashboardCountProjection> clicks = countMap(clickRepository.countByCampaignIds(ids));
        Map<Long, Long> conversions = simpleCounts(conversionRepository.countByCampaignIds(ids));
        Map<Long, DashboardEarningsProjection> earnings = earningsMap(commissionRepository.earningsByCampaignIds(ids));
        Map<Long, List<CommissionSummary>> refused = refusedCommissions(
                commissionRepository.refusedByCampaignIds(ids), Commission::getCampaignId);
        return page.map(campaign -> {
            Long id = campaign.id();
            DashboardCountProjection click = clicks.get(id);
            DashboardEarningsProjection income = earnings.get(id);
            BigDecimal pending = amount(income == null ? null : income.getPendingAmount());
            BigDecimal validated = amount(income == null ? null : income.getValidatedAmount());
            BigDecimal engaged = pending.add(validated);
            return new AdvertiserDashboardItem(id, campaign.name(), campaign.status(),
                    value(click == null ? null : click.getCount()), value(click == null ? null : click.getBillableCount()),
                    value(click == null ? null : click.getNonBillableCount()), conversions.getOrDefault(id, 0L),
                    pending, validated, engaged, campaign.budget(), campaign.budget().subtract(engaged),
                    refused.getOrDefault(id, List.of()));
        });
    }

    private Map<Long, DashboardCountProjection> countMap(List<DashboardCountProjection> rows) {
        return rows.stream().collect(Collectors.toMap(DashboardCountProjection::getOwnerId, Function.identity()));
    }

    private Map<Long, DashboardEarningsProjection> earningsMap(List<DashboardEarningsProjection> rows) {
        return rows.stream().collect(Collectors.toMap(DashboardEarningsProjection::getOwnerId, Function.identity()));
    }

    private Map<Long, Long> simpleCounts(List<DashboardSimpleCountProjection> rows) {
        return rows.stream().collect(Collectors.toMap(DashboardSimpleCountProjection::getOwnerId,
                DashboardSimpleCountProjection::getCount));
    }

    private <T> Map<Long, List<CommissionSummary>> refusedCommissions(
            List<Commission> rows, Function<Commission, Long> ownerId) {
        return rows.stream().collect(Collectors.groupingBy(ownerId, Collectors.mapping(commission -> {
            var conversion = commission.getConversion();
            return new CommissionSummary(commission.getId(), conversion == null ? null : conversion.getId(),
                    conversion == null ? null : conversion.getOrderNumber(), commission.getAmount(),
                    commission.getStatus(), commission.getRefusalReason());
        }, Collectors.toList())));
    }

    private long value(Long value) { return value == null ? 0L : value; }
    private BigDecimal amount(BigDecimal value) { return value == null ? ZERO : value; }
}
