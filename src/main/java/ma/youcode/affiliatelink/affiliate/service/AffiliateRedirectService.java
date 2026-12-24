package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.AffiliateRedirectResult;
import ma.youcode.affiliatelink.affiliate.entity.AffiliateClick;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.dto.CommissionResponse;
import ma.youcode.affiliatelink.affiliate.repository.AffiliateClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.common.config.AffiliateBusinessProperties;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics;
import ma.youcode.affiliatelink.offre.CampaignInfo;
import ma.youcode.affiliatelink.offre.OfferApi;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class AffiliateRedirectService {
    private final ParticipationRepository participationRepository;
    private final AffiliateClickRepository clickRepository;
    private final OfferApi offerApi;
    private final CommissionService commissionService;
    private final AffiliateBusinessProperties businessProperties;
    private final AffiliateMetrics metrics;
    private final VisitorIpHasher ipHasher;

    @Transactional
    public AffiliateRedirectResult recordClickAndGetDestination(
            String affiliateCode, String remoteIp) {
        Participation participation = participationRepository
                .findByAffiliateCodeForUpdate(affiliateCode)
                .orElseThrow(() -> {
                    log.warn("Affiliate redirect refused: reason=link_not_found");
                    return new ResourcesNotFoundException("Affiliate link not found");
                });
        if (!participation.isActive()) {
            log.warn("Affiliate redirect refused: reason=participation_inactive");
            throw new ResourcesNotFoundException("Affiliate link is no longer active");
        }

        CampaignInfo campaign = offerApi.getCampaign(participation.getCampaignId())
                .filter(info -> "ACTIVE".equals(info.status()))
                .orElseThrow(() -> {
                    log.warn("Affiliate redirect refused: reason=campaign_inactive_or_missing");
                    return new ResourcesNotFoundException("Campaign is not active");
                });

        String ipHash = ipHasher.hash(remoteIp);
        LocalDateTime now = LocalDateTime.now();
        boolean billable = !clickRepository
                .existsByParticipationIdAndVisitorIpHashAndBillableTrueAndClickedAtAfter(
                        participation.getId(), ipHash,
                        now.minus(businessProperties.billableClickInterval()));

        AffiliateClick click = new AffiliateClick();
        click.setParticipation(participation);
        click.setVisitorIpHash(ipHash);
        click.setBillable(billable);
        click.setClickedAt(now);
        click = clickRepository.save(click);
        CommissionResponse commission = null;
        try {
            commission = commissionService.createForClick(click, campaign);
        } catch (BusinessRuleException exception) {
            // The campaign cannot pay this click: the visitor is still redirected, without billing.
            billable = false;
            click.setBillable(false);
            log.warn("Affiliate click not billed: reason={}", exception.getMessage());
        }
        metrics.clic(billable);
        log.info("Affiliate click recorded: billable={}", billable);
        return new AffiliateRedirectResult(campaign.landingUrl(), click.getClickId(), billable,
                commission == null ? null : commission.id(), commission == null ? null : commission.amount(),
                commission == null ? null : commission.status());
    }
}
