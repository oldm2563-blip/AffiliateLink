
package ma.youcode.affiliatelink.offre.service;

import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.common.exceptions.ValidationException;
import ma.youcode.affiliatelink.common.events.CampaignUnavailable;
import ma.youcode.affiliatelink.offre.dto.CampaignMapper;
import ma.youcode.affiliatelink.offre.dto.CampaignResponseDTO;
import ma.youcode.affiliatelink.offre.dto.CreateCampaignRequestDTO;
import ma.youcode.affiliatelink.offre.entities.Campaign;
import ma.youcode.affiliatelink.offre.entities.Offre;
import ma.youcode.affiliatelink.offre.enums.CampaignStatus;
import ma.youcode.affiliatelink.offre.enums.PayoutModel;
import ma.youcode.affiliatelink.offre.repository.CampaignRepository;
import ma.youcode.affiliatelink.offre.repository.OffreRepository;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CampaignServiceTest {

    @Mock
    private CampaignRepository campaignRepository;

    @Mock
    private OffreRepository offreRepository;

    @Mock
    private ProfileApi profileApi;

    @Mock
    private CampaignMapper campaignMapper;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private CampaignService campaignService;

    private CurrentUser advertiserUser() {
        return new CurrentUser(100L, 5L, "ADVERTISER");
    }

    private Offre offre() {
        Offre offre = new Offre();
        offre.setId(10L);
        offre.setAdvertiserId(5L);
        return offre;
    }

    private Campaign campaign(Long id, Offre offre) {
        Campaign campaign = new Campaign();
        campaign.setId(id);
        campaign.setEndDate(LocalDate.now().plusDays(30));
        campaign.setOffre(offre);
        return campaign;
    }

    private CreateCampaignRequestDTO request(
            PayoutModel model,
            String payout,
            int endOffsetDays
    ) {
        LocalDate start = LocalDate.now();

        return new CreateCampaignRequestDTO(
                "Summer",
                start,
                start.plusDays(endOffsetDays),
                new BigDecimal("100"),
                model,
                new BigDecimal(payout)
        );
    }

    private void advertiserIsActive() {
        when(profileApi.advertiserExists(5L)).thenReturn(true);
        when(profileApi.isActiveAdvertiser(5L)).thenReturn(true);
    }

    // ---------- createCampaign ----------

    @Test
    void createCampaign_savesCampaign_whenRequestIsValid() {
        Offre offre = offre();
        Campaign mapped = new Campaign();

        CampaignResponseDTO expected =
                CampaignResponseDTO.builder().name("Summer").build();

        advertiserIsActive();

        when(offreRepository.findById(10L)).thenReturn(Optional.of(offre));
        when(campaignMapper.toEntity(any())).thenReturn(mapped);
        when(campaignRepository.save(mapped)).thenReturn(mapped);
        when(campaignMapper.toResponse(mapped)).thenReturn(expected);

        CampaignResponseDTO result = campaignService.createCampaign(
                10L,
                request(PayoutModel.CPC, "2", 10),
                advertiserUser()
        );

        assertThat(result).isEqualTo(expected);
        assertThat(mapped.getOffre()).isSameAs(offre);
    }

    @Test
    void createCampaign_throwsNotFound_whenOfferDoesNotExist() {
        when(offreRepository.findById(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> campaignService.createCampaign(
                10L,
                request(PayoutModel.CPC, "2", 10),
                advertiserUser()
        )).isInstanceOf(ResourcesNotFoundException.class);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void createCampaign_throwsValidation_whenEndDateIsNotAfterStartDate(
            int endOffsetDays
    ) {
        advertiserIsActive();

        when(offreRepository.findById(10L))
                .thenReturn(Optional.of(offre()));

        assertThatThrownBy(() -> campaignService.createCampaign(
                10L,
                request(PayoutModel.CPC, "2", endOffsetDays),
                advertiserUser()
        )).isInstanceOf(ValidationException.class);

        verify(campaignRepository, never()).save(any());
    }

    @Test
    void createCampaign_throwsValidation_whenPercentIsOver100() {
        advertiserIsActive();

        when(offreRepository.findById(10L))
                .thenReturn(Optional.of(offre()));

        assertThatThrownBy(() -> campaignService.createCampaign(
                10L,
                request(PayoutModel.CPA_PERCENT, "100.01", 10),
                advertiserUser()
        )).isInstanceOf(ValidationException.class);

        verify(campaignRepository, never()).save(any());
    }

    // ---------- updateCampaignStatus ----------

    @Test
    void updateStatus_throwsNotFound_whenCampaignDoesNotExist() {
        when(campaignRepository.findById(1L))
                .thenReturn(Optional.empty());

        assertThatThrownBy(() -> campaignService.updateCampaignStatus(
                1L,
                CampaignStatus.ACTIVE,
                advertiserUser()
        )).isInstanceOf(ResourcesNotFoundException.class);
    }

    @Test
    void updateStatus_toActive_pausesTheOtherActiveCampaignOfTheSameOffer() {
        Offre offre = offre();

        Campaign toActivate = campaign(1L, offre);
        Campaign alreadyActive = campaign(2L, offre);

        alreadyActive.activate(LocalDate.now());

        when(campaignRepository.findById(1L))
                .thenReturn(Optional.of(toActivate));

        when(campaignRepository.findByOffre_IdAndStatus(
                10L,
                CampaignStatus.ACTIVE
        )).thenReturn(List.of(toActivate, alreadyActive));

        campaignService.updateCampaignStatus(
                1L,
                CampaignStatus.ACTIVE,
                advertiserUser()
        );

        assertThat(toActivate.getStatus()).isEqualTo(CampaignStatus.ACTIVE);
        assertThat(alreadyActive.getStatus()).isEqualTo(CampaignStatus.PAUSED);
        verify(eventPublisher).publishEvent(new CampaignUnavailable(2L, "PAUSED"));
    }

    @Test
    void updateStatus_toPausedPublishesCampaignUnavailable() {
        Campaign active = campaign(1L, offre());
        active.activate(LocalDate.now());
        when(campaignRepository.findById(1L)).thenReturn(Optional.of(active));

        campaignService.updateCampaignStatus(1L, CampaignStatus.PAUSED, advertiserUser());

        verify(eventPublisher).publishEvent(new CampaignUnavailable(1L, "PAUSED"));
    }

    @Test
    void updateStatus_toActive_throwsBusinessRule_whenCampaignIsExpired() {
        Campaign expired = campaign(1L, offre());
        expired.setEndDate(LocalDate.now().minusDays(1));

        when(campaignRepository.findById(1L))
                .thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> campaignService.updateCampaignStatus(
                1L,
                CampaignStatus.ACTIVE,
                advertiserUser()
        )).isInstanceOf(BusinessRuleException.class);

        verify(campaignRepository, never()).save(any());
    }

    @Test
    void updateStatus_toPaused_throwsBusinessRule_whenCampaignIsDraft() {
        when(campaignRepository.findById(1L))
                .thenReturn(Optional.of(campaign(1L, offre())));

        assertThatThrownBy(() -> campaignService.updateCampaignStatus(
                1L,
                CampaignStatus.PAUSED,
                advertiserUser()
        )).isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void updateStatus_toDraft_throwsBusinessRule() {
        when(campaignRepository.findById(1L))
                .thenReturn(Optional.of(campaign(1L, offre())));

        assertThatThrownBy(() -> campaignService.updateCampaignStatus(
                1L,
                CampaignStatus.DRAFT,
                advertiserUser()
        )).isInstanceOf(BusinessRuleException.class);
    }
}
