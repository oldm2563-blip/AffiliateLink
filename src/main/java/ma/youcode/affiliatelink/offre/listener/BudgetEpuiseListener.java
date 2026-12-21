package ma.youcode.affiliatelink.offre.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.events.BudgetEpuise;
import ma.youcode.affiliatelink.common.events.CampaignUnavailable;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics.CausePause;
import ma.youcode.affiliatelink.offre.entities.Campaign;
import ma.youcode.affiliatelink.offre.enums.CampaignStatus;
import ma.youcode.affiliatelink.offre.repository.CampaignRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Slf4j
@Component
@RequiredArgsConstructor
class BudgetEpuiseListener {
    private final CampaignRepository campaignRepository;
    private final ApplicationEventPublisher eventPublisher;
    private final AffiliateMetrics metrics;

    @ApplicationModuleListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(BudgetEpuise event) {
        Campaign campaign = campaignRepository.findByIdForUpdate(event.campaignId()).orElse(null);
        if (campaign == null || campaign.getStatus() != CampaignStatus.ACTIVE) return;

        campaign.pause();
        campaignRepository.save(campaign);
        metrics.pauses(CausePause.BUDGET_EPUISE, 1);
        eventPublisher.publishEvent(new CampaignUnavailable(campaign.getId(), CampaignStatus.PAUSED.name()));
        log.info("Campaign {} paused after budget exhaustion; remaining {}",
                campaign.getId(), event.remainingBudget());
    }
}
