package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.offre.CampaignInfo;
import ma.youcode.affiliatelink.offre.OfferApi;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class ParticipationService {

    private final ParticipationRepository participationRepository;
    private final OfferApi offerApi;
    private final ProfileApi profileApi;

    @Transactional
    public Participation joinCampaign(Long campaignId, CurrentUser user) {

        if (user.profileId() == null || !profileApi.isActivePublisher(user.profileId())) {
            log.warn("Campaign participation refused: publisher is not active");
            throw new BusinessRuleException("Only active publishers can participate");
        }

        CampaignInfo campaign = offerApi.getCampaign(campaignId)
                .orElseThrow(() ->
                        new ResourcesNotFoundException("Campaign not found"));

        if (!"ACTIVE".equals(campaign.status())) {
            log.warn("Campaign participation refused: campaign is not active");
            throw new BusinessRuleException("Campaign is not active");
        }

        if (participationRepository.existsByPublisherIdAndCampaignId(
                user.profileId(), campaignId)) {
            log.warn("Campaign participation refused: duplicate participation");
            throw new BusinessRuleException(
                    "You are already participating in this campaign");
        }

        Participation participation = new Participation();
        participation.setPublisherId(user.profileId());
        participation.setCampaignId(campaignId);
        participation.setAffiliateCode(UUID.randomUUID().toString());

        try {
            Participation saved = participationRepository.save(participation);
            log.info("Campaign participation created");
            return saved;
        } catch (DataIntegrityViolationException exception) {
            // The unique constraint is the final guard against simultaneous duplicate joins.
            log.warn("Campaign participation refused: concurrent duplicate participation");
            throw new BusinessRuleException(
                    "You are already participating in this campaign");
        }
    }
}
