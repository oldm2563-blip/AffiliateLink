package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.entity.AffiliateClick;
import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;
import ma.youcode.affiliatelink.affiliate.repository.CommissionRepository;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.offre.OfferApi;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

class CommissionReviewTest {
    private final CommissionRepository repository = mock(CommissionRepository.class);
    private final OfferApi offerApi = mock(OfferApi.class);
    private final CommissionService service = new CommissionService(repository, offerApi,
            mock(ApplicationEventPublisher.class),
            new ma.youcode.affiliatelink.common.observability.AffiliateMetrics(
                    new io.micrometer.core.instrument.simple.SimpleMeterRegistry()));
    private Commission commission;

    @BeforeEach
    void setUp() {
        commission = new Commission();
        commission.setId(5L);
        commission.setCampaignId(8L);
        commission.setAdvertiserId(41L);
        commission.setAmount(new BigDecimal("50.00"));
        commission.setStatus(CommissionStatus.EN_ATTENTE);
        AffiliateClick click = new AffiliateClick();
        click.setId(12L);
        commission.setClick(click);
        when(repository.findByIdForUpdate(5L)).thenReturn(Optional.of(commission));
    }

    @Test
    void advertiserCanValidateAPendingCommission() {
        var result = service.validate(5L, 41L);
        assertThat(result.status()).isEqualTo(CommissionStatus.VALIDEE);
        verify(offerApi, never()).releaseBudget(anyLong(), any());
    }

    @Test
    void refusingReleasesBudgetAndStoresTheReason() {
        var result = service.refuse(5L, 41L, "Order cancelled");
        assertThat(result.status()).isEqualTo(CommissionStatus.REFUSEE);
        assertThat(result.refusalReason()).isEqualTo("Order cancelled");
        verify(offerApi).releaseBudget(8L, new BigDecimal("50.00"));
    }

    @Test
    void anotherAdvertiserCannotReviewTheCommission() {
        assertThatThrownBy(() -> service.validate(5L, 99L))
                .isInstanceOf(AccessDeniedException.class);
        verify(offerApi, never()).releaseBudget(anyLong(), any());
    }

    @Test
    void reviewedCommissionCannotBeChangedAgain() {
        commission.setStatus(CommissionStatus.VALIDEE);
        assertThatThrownBy(() -> service.refuse(5L, 41L, "No longer valid"))
                .isInstanceOf(BusinessRuleException.class);
        verify(offerApi, never()).releaseBudget(anyLong(), any());
    }
}
