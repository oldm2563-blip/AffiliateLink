package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.CommissionResponse;
import ma.youcode.affiliatelink.affiliate.entity.AffiliateClick;
import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.enums.CommissionSourceType;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import ma.youcode.affiliatelink.common.events.BudgetEpuise;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics.DecisionCommission;
import ma.youcode.affiliatelink.offre.BudgetReservation;
import ma.youcode.affiliatelink.offre.CampaignInfo;
import ma.youcode.affiliatelink.offre.OfferApi;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Service
@RequiredArgsConstructor
public class CommissionService {
    private final CommissionRepository repository;
    private final OfferApi offerApi;
    private final ApplicationEventPublisher events;
    private final AffiliateMetrics metrics;

    @Transactional(noRollbackFor = BusinessRuleException.class)
    public CommissionResponse createForClick(AffiliateClick click, CampaignInfo campaign) {
        if (!click.isBillable() || !"CPC".equals(campaign.payoutModel())) return null;
        return create(CommissionSourceType.CLICK, click.getId(), click, null, campaign,
                campaign.payoutValue());
    }

    @Transactional(readOnly = true)
    public CommissionResponse findForClick(Long clickId) {
        return repository.findBySourceTypeAndSourceId(CommissionSourceType.CLICK, clickId)
                .map(this::response).orElse(null);
    }

    @Transactional(readOnly = true)
    public CommissionResponse findForConversion(Long conversionId) {
        return repository.findByConversionId(conversionId).map(this::response).orElse(null);
    }

    @Transactional(readOnly = true)
    public BigDecimal remainingBudget(Long campaignId) {
        return offerApi.getRemainingBudget(campaignId);
    }

    @Transactional
    public CommissionResponse createForConversion(Conversion conversion, CampaignInfo campaign) {
        BigDecimal amount = switch (campaign.payoutModel()) {
            case "CPL", "CPA", "CPA_FIXED" -> campaign.payoutValue();
            case "CPA_PERCENT" -> {
                if (conversion.getSaleAmount() == null)
                    throw new BusinessRuleException("saleAmount is required for CPA_PERCENT campaigns");
                yield conversion.getSaleAmount().multiply(campaign.payoutValue())
                        .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
            }
            default -> throw new BusinessRuleException("Campaign payout model cannot generate this commission");
        };
        return create(CommissionSourceType.CONVERSION, conversion.getId(), conversion.getClick(),
                conversion, campaign, amount);
    }

    private CommissionResponse create(CommissionSourceType type, Long sourceId, AffiliateClick click,
                                      Conversion conversion, CampaignInfo campaign, BigDecimal amount) {
        var existing = repository.findBySourceTypeAndSourceId(type, sourceId);
        if (existing.isPresent()) return response(existing.get());
        BigDecimal rounded = amount.setScale(2, RoundingMode.HALF_UP);
        if (rounded.signum() <= 0) throw new BusinessRuleException("Commission amount must be positive");
        BudgetReservation reservation = offerApi.reserveBudget(campaign.id(), rounded);
        Commission commission = new Commission();
        commission.setClick(click);
        commission.setConversion(conversion);
        commission.setCampaignId(campaign.id());
        commission.setAdvertiserId(campaign.advertiserId());
        commission.setPublisherId(click.getParticipation().getPublisherId());
        commission.setSourceType(type);
        commission.setSourceId(sourceId);
        commission.setAmount(rounded);
        commission.setStatus(CommissionStatus.EN_ATTENTE);
        Commission saved = repository.save(commission);
        metrics.commission(campaign.payoutModel());
        if (reservation.exhausted()) {
            events.publishEvent(new BudgetEpuise(campaign.id(), reservation.remainingBudget()));
        }
        return response(saved);
    }

    private CommissionResponse response(Commission commission) {
        return new CommissionResponse(commission.getId(), commission.getCampaignId(),
                commission.getClick().getId(), commission.getConversion() == null ? null : commission.getConversion().getId(),
                commission.getAmount(), commission.getStatus(), commission.getRefusalReason());
    }

    @Transactional
    public CommissionResponse validate(Long commissionId, Long advertiserId) {
        Commission commission = repository.findByIdForUpdate(commissionId)
                .orElseThrow(() -> new ResourcesNotFoundException("Commission not found"));
        ensureOwnerAndPending(commission, advertiserId);
        commission.setStatus(CommissionStatus.VALIDEE);
        metrics.decision(DecisionCommission.VALIDEE);
        return response(commission);
    }

    @Transactional
    public CommissionResponse refuse(Long commissionId, Long advertiserId, String reason) {
        Commission commission = repository.findByIdForUpdate(commissionId)
                .orElseThrow(() -> new ResourcesNotFoundException("Commission not found"));
        ensureOwnerAndPending(commission, advertiserId);
        offerApi.releaseBudget(commission.getCampaignId(), commission.getAmount());
        commission.setStatus(CommissionStatus.REFUSEE);
        commission.setRefusalReason(reason.trim());
        metrics.decision(DecisionCommission.REFUSEE);
        return response(commission);
    }

    private void ensureOwnerAndPending(Commission commission, Long advertiserId) {
        if (!commission.getAdvertiserId().equals(advertiserId)) {
            throw new org.springframework.security.access.AccessDeniedException(
                    "You can only review commissions for your campaigns");
        }
        if (commission.getStatus() != CommissionStatus.EN_ATTENTE) {
            throw new BusinessRuleException("Commission has already been reviewed");
        }
    }
}
