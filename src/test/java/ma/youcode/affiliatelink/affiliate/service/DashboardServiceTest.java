package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.entity.AffiliateClick;
import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.repository.*;
import ma.youcode.affiliatelink.offre.CampaignInfo;
import ma.youcode.affiliatelink.offre.OfferApi;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class DashboardServiceTest {
    private final ParticipationRepository participationRepository = mock(ParticipationRepository.class);
    private final AffiliateClickRepository clickRepository = mock(AffiliateClickRepository.class);
    private final ConversionRepository conversionRepository = mock(ConversionRepository.class);
    private final CommissionRepository commissionRepository = mock(CommissionRepository.class);
    private final OfferApi offerApi = mock(OfferApi.class);
    private final DashboardService service = new DashboardService(participationRepository, clickRepository,
            conversionRepository, commissionRepository, offerApi);

    @Test
    void publisherDashboardIsScopedAndShowsRefusalReasonWithoutCountingItAsEarnings() {
        Pageable pageable = PageRequest.of(0, 20);
        Participation participation = new Participation();
        participation.setId(11L);
        participation.setPublisherId(7L);
        participation.setCampaignId(31L);
        participation.setAffiliateCode("aff-code");
        when(participationRepository.findByPublisherId(7L, pageable))
                .thenReturn(new PageImpl<>(List.of(participation), pageable, 1));

        var clickCounts = mock(DashboardCountProjection.class);
        when(clickCounts.getOwnerId()).thenReturn(11L);
        when(clickCounts.getCount()).thenReturn(3L);
        when(clickCounts.getBillableCount()).thenReturn(2L);
        when(clickCounts.getNonBillableCount()).thenReturn(1L);
        when(clickRepository.countByParticipationIds(List.of(11L))).thenReturn(List.of(clickCounts));

        var conversionCount = mock(DashboardSimpleCountProjection.class);
        when(conversionCount.getOwnerId()).thenReturn(11L);
        when(conversionCount.getCount()).thenReturn(2L);
        when(conversionRepository.countByParticipationIds(List.of(11L))).thenReturn(List.of(conversionCount));

        var earnings = mock(DashboardEarningsProjection.class);
        when(earnings.getOwnerId()).thenReturn(11L);
        when(earnings.getPendingAmount()).thenReturn(new BigDecimal("0.00"));
        when(earnings.getValidatedAmount()).thenReturn(new BigDecimal("50.00"));
        when(commissionRepository.earningsByParticipationIds(List.of(11L))).thenReturn(List.of(earnings));

        Conversion conversion = new Conversion();
        conversion.setId(91L);
        conversion.setOrderNumber("CMD-1002");
        AffiliateClick click = new AffiliateClick();
        click.setParticipation(participation);
        Commission refused = new Commission();
        refused.setId(12L);
        refused.setClick(click);
        refused.setConversion(conversion);
        refused.setAmount(new BigDecimal("50.00"));
        refused.setStatus(CommissionStatus.REFUSEE);
        refused.setRefusalReason("Commande annulée");
        when(commissionRepository.refusedByParticipationIds(List.of(11L))).thenReturn(List.of(refused));

        var result = service.publisherDashboard(7L, pageable);
        var item = result.getContent().get(0);

        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(item.clicks()).isEqualTo(3);
        assertThat(item.billableClicks()).isEqualTo(2);
        assertThat(item.nonBillableClicks()).isEqualTo(1);
        assertThat(item.conversions()).isEqualTo(2);
        assertThat(item.totalEarnings()).isEqualByComparingTo("50.00");
        assertThat(item.refusedCommissions()).singleElement().satisfies(row -> {
            assertThat(row.refusalReason()).isEqualTo("Commande annulée");
            assertThat(row.orderNumber()).isEqualTo("CMD-1002");
        });
        verify(participationRepository).findByPublisherId(7L, pageable);
    }

    @Test
    void advertiserDashboardUsesOnlyAdvertisersCampaignPageAndShowsCommittedBudget() {
        Pageable pageable = PageRequest.of(0, 20);
        CampaignInfo campaign = new CampaignInfo(31L, 8L, 42L, "Crème solaire", LocalDate.now(),
                LocalDate.now().plusDays(10), new BigDecimal("1000.00"), "CPA_FIXED",
                new BigDecimal("50.00"), "ACTIVE", "https://brand.example");
        when(offerApi.getCampaignsForAdvertiser(42L, pageable))
                .thenReturn(new PageImpl<>(List.of(campaign), pageable, 1));
        var clickCounts = mock(DashboardCountProjection.class);
        when(clickCounts.getOwnerId()).thenReturn(31L);
        when(clickCounts.getCount()).thenReturn(3L);
        when(clickCounts.getBillableCount()).thenReturn(2L);
        when(clickCounts.getNonBillableCount()).thenReturn(1L);
        when(clickRepository.countByCampaignIds(List.of(31L))).thenReturn(List.of(clickCounts));
        var conversionCount = mock(DashboardSimpleCountProjection.class);
        when(conversionCount.getOwnerId()).thenReturn(31L);
        when(conversionCount.getCount()).thenReturn(2L);
        when(conversionRepository.countByCampaignIds(List.of(31L))).thenReturn(List.of(conversionCount));
        var earnings = mock(DashboardEarningsProjection.class);
        when(earnings.getOwnerId()).thenReturn(31L);
        when(earnings.getPendingAmount()).thenReturn(new BigDecimal("0.00"));
        when(earnings.getValidatedAmount()).thenReturn(new BigDecimal("50.00"));
        when(commissionRepository.earningsByCampaignIds(List.of(31L))).thenReturn(List.of(earnings));
        when(commissionRepository.refusedByCampaignIds(List.of(31L))).thenReturn(List.of());

        var item = service.advertiserDashboard(42L, pageable).getContent().get(0);

        assertThat(item.clicks()).isEqualTo(3);
        assertThat(item.conversions()).isEqualTo(2);
        assertThat(item.totalEarnings()).isEqualByComparingTo("50.00");
        assertThat(item.campaignBudget()).isEqualByComparingTo("1000.00");
        assertThat(item.remainingBudget()).isEqualByComparingTo("950.00");
        verify(offerApi).getCampaignsForAdvertiser(42L, pageable);
    }
}
