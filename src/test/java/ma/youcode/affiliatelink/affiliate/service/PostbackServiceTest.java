package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.dto.PostbackRequest;
import ma.youcode.affiliatelink.affiliate.dto.CommissionResponse;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.entity.AffiliateClick;
import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;
import ma.youcode.affiliatelink.affiliate.repository.AffiliateClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.common.exceptions.BudgetEpuiseException;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.common.config.AffiliateBusinessProperties;
import ma.youcode.affiliatelink.affiliate.observability.PostbackObservations;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.micrometer.observation.ObservationRegistry;
import ma.youcode.affiliatelink.offre.CampaignInfo;
import ma.youcode.affiliatelink.offre.OfferApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PostbackServiceTest {

    private static final Long ADVERTISER_ID = 41L;
    private static final Long CAMPAIGN_ID = 31L;
    private static final String CLICK_ID = "8c3960fe-470e-4bfa-b17b-716d887bdc85";

    @Mock
    private ConversionRepository conversionRepository;
    @Mock
    private AffiliateClickRepository clickRepository;
    @Mock
    private OfferApi offerApi;
    @Mock
    private CommissionService commissionService;

    private PostbackService service;
    private SimpleMeterRegistry registry;
    private AffiliateClick click;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        service = new PostbackService(conversionRepository, clickRepository, offerApi, commissionService,
                new AffiliateBusinessProperties(Duration.ofDays(30), Duration.ofMinutes(10), 5),
                new AffiliateMetrics(registry),
                new PostbackObservations(ObservationRegistry.create()));
        Participation participation = new Participation();
        participation.setId(12L);
        participation.setCampaignId(CAMPAIGN_ID);
        click = new AffiliateClick();
        click.setId(52L);
        click.setClickId(CLICK_ID);
        click.setParticipation(participation);
        click.setClickedAt(LocalDateTime.now().minusDays(1));
    }

    @Test
    void createsASaleConversionForTheCampaignAdvertiser() {
        PostbackRequest request = request("CMD-1001", ConversionType.SALE);
        stubNewPostback(request, campaign(ADVERTISER_ID, "CPA_FIXED"));
        when(conversionRepository.save(any(Conversion.class))).thenAnswer(invocation -> {
            Conversion conversion = invocation.getArgument(0);
            conversion.setId(73L);
            return conversion;
        });
        when(commissionService.createForConversion(any(Conversion.class), any(CampaignInfo.class)))
                .thenReturn(new CommissionResponse(91L, CAMPAIGN_ID, 52L, 73L,
                        BigDecimal.valueOf(50), CommissionStatus.EN_ATTENTE));
        when(commissionService.remainingBudget(CAMPAIGN_ID)).thenReturn(BigDecimal.valueOf(950));

        var response = service.declare(ADVERTISER_ID, request);

        ArgumentCaptor<Conversion> conversionCaptor = ArgumentCaptor.forClass(Conversion.class);
        verify(conversionRepository).save(conversionCaptor.capture());
        Conversion saved = conversionCaptor.getValue();
        assertThat(saved.getClick()).isSameAs(click);
        assertThat(saved.getAdvertiserId()).isEqualTo(ADVERTISER_ID);
        assertThat(saved.getOrderNumber()).isEqualTo("CMD-1001");
        assertThat(saved.getConversionType()).isEqualTo(ConversionType.SALE);
        assertThat(response.created()).isTrue();
        assertThat(response.conversionId()).isEqualTo(73L);
        assertPostbackMetric("accepte", "AUCUNE");
    }

    @Test
    void duplicateOrderReturnsTheExistingConversionBeforeLookingUpTheClick() {
        PostbackRequest request = request("CMD-1001", ConversionType.SALE);
        Conversion existing = new Conversion();
        existing.setId(73L);
        when(conversionRepository.findByAdvertiserIdAndOrderNumber(ADVERTISER_ID, "CMD-1001"))
                .thenReturn(Optional.of(existing));

        var response = service.declare(ADVERTISER_ID, request);

        assertThat(response.created()).isFalse();
        assertThat(response.conversionId()).isEqualTo(73L);
        verify(clickRepository, never()).findByClickId(any());
        verify(conversionRepository, never()).save(any());
        assertPostbackMetric("doublon", "AUCUNE");
    }

    @Test
    void rejectsAnUnknownClick() {
        PostbackRequest request = request("CMD-1001", ConversionType.SALE);
        when(conversionRepository.findByAdvertiserIdAndOrderNumber(ADVERTISER_ID, "CMD-1001"))
                .thenReturn(Optional.empty());
        when(clickRepository.findByClickId(CLICK_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.declare(ADVERTISER_ID, request))
                .isInstanceOf(ResourcesNotFoundException.class);
        verify(conversionRepository, never()).save(any());
        assertPostbackMetric("refuse", "CLIC_INCONNU");
    }

    @Test
    void rejectsClicksBelongingToAnotherAdvertiser() {
        PostbackRequest request = request("CMD-1001", ConversionType.SALE);
        stubNewPostback(request, campaign(99L, "CPA_FIXED"));

        assertThatThrownBy(() -> service.declare(ADVERTISER_ID, request))
                .isInstanceOf(AccessDeniedException.class);
        verify(conversionRepository, never()).save(any());
        assertPostbackMetric("refuse", "AUTRE_MARQUE");
    }

    @Test
    void rejectsClicksOutsideTheThirtyDayAttributionWindow() {
        PostbackRequest request = request("CMD-1001", ConversionType.SALE);
        click.setClickedAt(LocalDateTime.now().minusDays(31));
        stubNewPostback(request, campaign(ADVERTISER_ID, "CPA_FIXED"));

        assertThatThrownBy(() -> service.declare(ADVERTISER_ID, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Attribution window");
        verify(conversionRepository, never()).save(any());
        assertPostbackMetric("refuse", "FENETRE_DEPASSEE");
    }

    @Test
    void rejectsAConversionTypeThatDoesNotMatchThePayoutModel() {
        PostbackRequest request = request("CMD-1001", ConversionType.SIGNUP);
        stubNewPostback(request, campaign(ADVERTISER_ID, "CPA_FIXED"));

        assertThatThrownBy(() -> service.declare(ADVERTISER_ID, request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("does not match");
        verify(conversionRepository, never()).save(any());
        assertPostbackMetric("refuse", "TYPE_INCOMPATIBLE");
    }

    @Test
    void acceptsSignupsForCplCampaigns() {
        PostbackRequest request = request("LEAD-1001", ConversionType.SIGNUP);
        stubNewPostback(request, campaign(ADVERTISER_ID, "CPL"));
        when(conversionRepository.save(any(Conversion.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(commissionService.createForConversion(any(Conversion.class), any(CampaignInfo.class)))
                .thenReturn(new CommissionResponse(91L, CAMPAIGN_ID, 52L, 73L,
                        BigDecimal.valueOf(50), CommissionStatus.EN_ATTENTE));

        var response = service.declare(ADVERTISER_ID, request);

        assertThat(response.created()).isTrue();
        verify(conversionRepository).save(any(Conversion.class));
    }

    @Test
    void refusesWhenTheCampaignBudgetIsExhausted() {
        PostbackRequest request = request("CMD-2001", ConversionType.SALE);
        stubNewPostback(request, campaign(ADVERTISER_ID, "CPA_FIXED"));
        when(conversionRepository.save(any(Conversion.class))).thenAnswer(invocation -> invocation.getArgument(0));
        when(commissionService.createForConversion(any(Conversion.class), any(CampaignInfo.class)))
                .thenThrow(new BudgetEpuiseException("Campaign budget is insufficient"));

        assertThatThrownBy(() -> service.declare(ADVERTISER_ID, request))
                .isInstanceOf(BusinessRuleException.class);
        assertPostbackMetric("refuse", "BUDGET_EPUISE");
    }

    private void assertPostbackMetric(String resultat, String raison) {
        var timer = registry.get("affiliate.postbacks").tags("resultat", resultat, "raison", raison).timer();
        assertThat(timer.count()).isEqualTo(1);
        assertThat(timer.getId().getTags()).extracting(io.micrometer.core.instrument.Tag::getKey)
                .containsExactlyInAnyOrder("resultat", "raison");
    }

    private void stubNewPostback(PostbackRequest request, CampaignInfo campaign) {
        when(conversionRepository.findByAdvertiserIdAndOrderNumber(ADVERTISER_ID, request.orderNumber()))
                .thenReturn(Optional.empty());
        when(clickRepository.findByClickId(request.clickId())).thenReturn(Optional.of(click));
        when(offerApi.getCampaign(CAMPAIGN_ID)).thenReturn(Optional.of(campaign));
    }

    private PostbackRequest request(String orderNumber, ConversionType type) {
        return new PostbackRequest(CLICK_ID, orderNumber, type);
    }

    private CampaignInfo campaign(Long advertiserId, String payoutModel) {
        return new CampaignInfo(CAMPAIGN_ID, 8L, advertiserId, "Summer", LocalDate.now(),
                LocalDate.now().plusDays(30), BigDecimal.valueOf(1000), payoutModel,
                BigDecimal.valueOf(50), "ACTIVE", "https://brand.example/campaign");
    }
}
