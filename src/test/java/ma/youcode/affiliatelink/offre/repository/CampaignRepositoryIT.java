package ma.youcode.affiliatelink.offre.repository;

import ma.youcode.affiliatelink.AbstractMySqlIT;
import ma.youcode.affiliatelink.offre.entities.Campaign;
import ma.youcode.affiliatelink.offre.entities.Offre;
import ma.youcode.affiliatelink.offre.enums.CampaignStatus;
import ma.youcode.affiliatelink.offre.enums.Niche;
import ma.youcode.affiliatelink.offre.enums.PayoutModel;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.PageRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class CampaignRepositoryIT extends AbstractMySqlIT {

    @Autowired
    private CampaignRepository campaignRepository;
    @Autowired
    private OffreRepository offreRepository;

    private Offre saveOffre(Long advertiserId) {
        Offre offre = new Offre();
        offre.setTitle("Offer");
        offre.setDescription("Description");
        offre.setLandingUrl("https://shop.com");
        offre.setNiche(Niche.TECH);
        offre.setAdvertiserId(advertiserId);
        return offreRepository.save(offre);
    }

    private Campaign addCampaign(Offre offre, String name, boolean active) {
        Campaign campaign = new Campaign();
        campaign.setName(name);
        campaign.setStartDate(LocalDate.now());
        campaign.setEndDate(LocalDate.now().plusDays(30));
        campaign.setBudget(new BigDecimal("100.00"));
        campaign.setPayoutModel(PayoutModel.CPC);
        campaign.setPayoutValue(new BigDecimal("0.50"));
        if (active) {
            campaign.activate(LocalDate.now());
        }
        offre.addCampaign(campaign);
        return campaignRepository.save(campaign);
    }

    private List<String> names(List<Campaign> campaigns) {
        return campaigns.stream().map(Campaign::getName).toList();
    }

    @Test
    void findByStatus_returnsOnlyCampaignsWithThatStatus() {
        // Given
        Offre offre = saveOffre(1L);
        addCampaign(offre, "active one", true);
        addCampaign(offre, "draft one", false);

        // When
        var page = campaignRepository.findByStatus(CampaignStatus.DRAFT, PageRequest.of(0, 10));

        // Then
        assertThat(names(page.getContent())).containsExactly("draft one");
    }

    @Test
    void findByOffreIdAndStatus_returnsActiveCampaignsOfThatOfferOnly() {
        // Given
        Offre offre = saveOffre(1L);
        Offre otherOffre = saveOffre(1L);
        addCampaign(offre, "active on offer", true);
        addCampaign(offre, "draft on offer", false);
        addCampaign(otherOffre, "active on other offer", true);

        // When
        List<Campaign> result = campaignRepository.findByOffre_IdAndStatus(offre.getId(), CampaignStatus.ACTIVE);

        // Then
        assertThat(names(result)).containsExactly("active on offer");
    }

    @Test
    void findByAdvertiserIdAndStatus_returnsActiveCampaignsOfThatAdvertiserOnly() {
        // Given
        Offre mine = saveOffre(1L);
        Offre theirs = saveOffre(2L);
        addCampaign(mine, "my active", true);
        addCampaign(mine, "my draft", false);
        addCampaign(theirs, "their active", true);

        // When
        List<Campaign> result = campaignRepository.findByOffre_AdvertiserIdAndStatus(1L, CampaignStatus.ACTIVE);

        // Then
        assertThat(names(result)).containsExactly("my active");
    }
}
