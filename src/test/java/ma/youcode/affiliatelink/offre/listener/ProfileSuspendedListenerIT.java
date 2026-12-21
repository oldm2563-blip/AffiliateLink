package ma.youcode.affiliatelink.offre.listener;

import ma.youcode.affiliatelink.AbstractMySqlIT;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics;
import ma.youcode.affiliatelink.offre.entities.Campaign;
import ma.youcode.affiliatelink.offre.entities.Offre;
import ma.youcode.affiliatelink.offre.enums.CampaignStatus;
import ma.youcode.affiliatelink.offre.enums.Niche;
import ma.youcode.affiliatelink.offre.enums.PayoutModel;
import ma.youcode.affiliatelink.offre.notification.PublisherNotifier;
import ma.youcode.affiliatelink.offre.repository.CampaignRepository;
import ma.youcode.affiliatelink.offre.repository.OffreRepository;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.event.ProfileSuspended;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Module test: only the "offre" module is started.
 * The profile module is replaced by a mocked ProfileApi.
 */
@ApplicationModuleTest
class ProfileSuspendedListenerIT extends AbstractMySqlIT {

    @Autowired
    private ApplicationEventPublisher eventPublisher;
    @Autowired
    private TransactionTemplate transactionTemplate;
    @Autowired
    private OffreRepository offreRepository;
    @Autowired
    private CampaignRepository campaignRepository;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private ProfileApi profileApi;
    @MockitoBean
    private PublisherNotifier publisherNotifier;
    @MockitoBean
    private AffiliateMetrics affiliateMetrics;

    @AfterEach
    void cleanUp() {
        cleanDatabase(jdbcTemplate);
    }

    private Campaign saveActiveCampaign(Long advertiserId) {
        Offre offre = new Offre();
        offre.setTitle("Offer");
        offre.setDescription("Description");
        offre.setLandingUrl("https://shop.com");
        offre.setNiche(Niche.TECH);
        offre.setAdvertiserId(advertiserId);

        Campaign campaign = new Campaign();
        campaign.setName("Summer");
        campaign.setStartDate(LocalDate.now());
        campaign.setEndDate(LocalDate.now().plusDays(30));
        campaign.setBudget(new BigDecimal("100.00"));
        campaign.setPayoutModel(PayoutModel.CPC);
        campaign.setPayoutValue(new BigDecimal("0.50"));
        campaign.activate(LocalDate.now());
        offre.addCampaign(campaign);

        return offreRepository.save(offre).getCampaigns().get(0);
    }

    private void publishProfileSuspended(Long profileId) {
        // the listener only runs after the publishing transaction commits
        transactionTemplate.executeWithoutResult(
                tx -> eventPublisher.publishEvent(new ProfileSuspended(profileId)));
    }

    @Test
    void onProfileSuspended_pausesActiveCampaignsOfThatAdvertiser() {
        // Given
        Campaign campaign = saveActiveCampaign(7L);

        // When
        publishProfileSuspended(7L);

        // Then
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(campaignRepository.findById(campaign.getId()).orElseThrow().getStatus())
                        .isEqualTo(CampaignStatus.PAUSED));
    }

    @Test
    void onProfileSuspended_notifiesActivePublishers() {
        // Given
        saveActiveCampaign(7L);
        when(profileApi.findActivePublisherEmails()).thenReturn(List.of("pub@mail.com"));

        // When
        publishProfileSuspended(7L);

        // Then
        verify(publisherNotifier, timeout(10_000)).notifyStopSharing(List.of("pub@mail.com"));
    }

    @Test
    void onProfileSuspended_leavesOtherAdvertisersCampaignsActive() {
        // Given
        Campaign suspendedOne = saveActiveCampaign(7L);
        Campaign otherOne = saveActiveCampaign(8L);

        // When
        publishProfileSuspended(7L);

        // Then
        await().atMost(Duration.ofSeconds(10)).untilAsserted(() ->
                assertThat(campaignRepository.findById(suspendedOne.getId()).orElseThrow().getStatus())
                        .isEqualTo(CampaignStatus.PAUSED));
        assertThat(campaignRepository.findById(otherOne.getId()).orElseThrow().getStatus())
                .isEqualTo(CampaignStatus.ACTIVE);
    }
}
