package ma.youcode.affiliatelink.affiliate.listener;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.common.events.CampaignUnavailable;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.annotation.Propagation;

@Slf4j
@Component
@RequiredArgsConstructor
class CampaignUnavailableListener {
    private final ParticipationRepository participationRepository;

    @ApplicationModuleListener
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    void on(CampaignUnavailable event) {
        int disabled = participationRepository.deactivateByCampaignId(event.campaignId());
        log.info("Campaign {} became {}; disabled {} participation(s)",
                event.campaignId(), event.status(), disabled);
    }
}
