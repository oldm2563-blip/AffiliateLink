package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.dto.AffiliateRedirectResult;
import ma.youcode.affiliatelink.affiliate.entity.AffiliateClick;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.repository.AffiliateClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.common.config.AffiliateBusinessProperties;
import ma.youcode.affiliatelink.offre.CampaignInfo;
import ma.youcode.affiliatelink.offre.OfferApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AffiliateRedirectServiceTest {

    @Mock
    private ParticipationRepository participationRepository;
    @Mock
    private AffiliateClickRepository clickRepository;
    @Mock
    private OfferApi offerApi;
    @Mock
    private CommissionService commissionService;

    private AffiliateRedirectService service;
    private Participation participation;

    @BeforeEach
    void setUp() {
        service = new AffiliateRedirectService(participationRepository, clickRepository, offerApi, commissionService,
                new AffiliateBusinessProperties(Duration.ofDays(30), Duration.ofMinutes(10), 5),
                new ma.youcode.affiliatelink.common.observability.AffiliateMetrics(
                        new io.micrometer.core.instrument.simple.SimpleMeterRegistry()),
                new VisitorIpHasher("test-ip-hash-secret"));
        participation = new Participation();
        participation.setId(12L);
        participation.setCampaignId(31L);
        participation.setAffiliateCode("affiliate-code");
    }

    private void stubValidClickFlow() {
        when(participationRepository.findByAffiliateCodeForUpdate("affiliate-code"))
                .thenReturn(Optional.of(participation));
        when(offerApi.getCampaign(31L)).thenReturn(Optional.of(activeCampaign()));
        when(clickRepository.save(any(AffiliateClick.class))).thenAnswer(invocation -> {
            AffiliateClick click = invocation.getArgument(0);
            click.setClickId(UUID.randomUUID().toString());
            return click;
        });
    }

    @Test
    void recordsAnUnseenVisitorAsBillableAndStoresOnlyAnIpHash() {
        stubValidClickFlow();
        when(clickRepository.existsByParticipationIdAndVisitorIpHashAndBillableTrueAndClickedAtAfter(
                eq(12L), anyString(), any(LocalDateTime.class))).thenReturn(false);

        AffiliateRedirectResult result = service.recordClickAndGetDestination("affiliate-code", "203.0.113.7");

        ArgumentCaptor<AffiliateClick> clickCaptor = ArgumentCaptor.forClass(AffiliateClick.class);
        verify(clickRepository).save(clickCaptor.capture());
        AffiliateClick click = clickCaptor.getValue();
        assertThat(click.isBillable()).isTrue();
        assertThat(click.getVisitorIpHash()).hasSize(64).isNotEqualTo("203.0.113.7");
        assertThat(result.landingUrl()).isEqualTo("https://brand.example/campaign?source=site");
        assertThat(result.clickId()).isEqualTo(click.getClickId());
        assertThat(result.billable()).isTrue();
    }

    @Test
    void recordsARepeatedVisitorAsNonBillableButStillReturnsANewClickId() {
        stubValidClickFlow();
        when(clickRepository.existsByParticipationIdAndVisitorIpHashAndBillableTrueAndClickedAtAfter(
                eq(12L), anyString(), any(LocalDateTime.class))).thenReturn(false, true);

        AffiliateRedirectResult first = service.recordClickAndGetDestination("affiliate-code", "203.0.113.7");
        AffiliateRedirectResult second = service.recordClickAndGetDestination("affiliate-code", "203.0.113.7");

        assertThat(first.clickId()).isNotEqualTo(second.clickId());
        assertThat(first.billable()).isTrue();
        assertThat(second.billable()).isFalse();
        verify(clickRepository, org.mockito.Mockito.times(2)).save(any(AffiliateClick.class));
    }

    @Test
    void rejectsUnknownAffiliateCodesWithoutSavingAClick() {
        when(participationRepository.findByAffiliateCodeForUpdate("missing")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.recordClickAndGetDestination("missing", "203.0.113.7"))
                .isInstanceOf(ResourcesNotFoundException.class);

        verify(clickRepository, org.mockito.Mockito.never()).save(any(AffiliateClick.class));
    }

    @Test
    void rejectsLinksForCampaignsThatAreNoLongerActive() {
        when(participationRepository.findByAffiliateCodeForUpdate("affiliate-code"))
                .thenReturn(Optional.of(participation));
        when(offerApi.getCampaign(31L)).thenReturn(Optional.of(inactiveCampaign()));

        assertThatThrownBy(() -> service.recordClickAndGetDestination("affiliate-code", "203.0.113.7"))
                .isInstanceOf(ResourcesNotFoundException.class);

        verify(clickRepository, org.mockito.Mockito.never()).save(any(AffiliateClick.class));
    }

    @Test
    void rejectsParticipationsDisabledByUnavailableCampaignEvents() {
        participation.setActive(false);
        when(participationRepository.findByAffiliateCodeForUpdate("affiliate-code"))
                .thenReturn(Optional.of(participation));

        assertThatThrownBy(() -> service.recordClickAndGetDestination("affiliate-code", "203.0.113.7"))
                .isInstanceOf(ResourcesNotFoundException.class)
                .hasMessageContaining("no longer active");

        verify(offerApi, org.mockito.Mockito.never()).getCampaign(any());
        verify(clickRepository, org.mockito.Mockito.never()).save(any(AffiliateClick.class));
    }

    private CampaignInfo activeCampaign() {
        return new CampaignInfo(31L, 8L, 42L, "Summer", LocalDate.now(), LocalDate.now().plusDays(10),
                BigDecimal.valueOf(100), "CPC", BigDecimal.valueOf(4), "ACTIVE",
                "https://brand.example/campaign?source=site");
    }

    private CampaignInfo inactiveCampaign() {
        CampaignInfo active = activeCampaign();
        return new CampaignInfo(active.id(), active.offreId(), active.advertiserId(), active.name(),
                active.startDate(), active.endDate(), active.budget(), active.payoutModel(),
                active.payoutValue(), "PAUSED", active.landingUrl());
    }
}
