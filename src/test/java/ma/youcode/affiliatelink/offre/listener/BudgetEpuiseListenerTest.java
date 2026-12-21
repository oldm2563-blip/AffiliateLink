package ma.youcode.affiliatelink.offre.listener;

import ma.youcode.affiliatelink.common.events.BudgetEpuise;
import ma.youcode.affiliatelink.common.events.CampaignUnavailable;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics;
import ma.youcode.affiliatelink.offre.entities.Campaign;
import ma.youcode.affiliatelink.offre.enums.CampaignStatus;
import ma.youcode.affiliatelink.offre.repository.CampaignRepository;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.mockito.Mockito.*;

class BudgetEpuiseListenerTest {
    @Test
    void exhaustedActiveCampaignIsPausedAndSignalsItsUnavailableState() {
        CampaignRepository repository = mock(CampaignRepository.class);
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
        BudgetEpuiseListener listener = new BudgetEpuiseListener(repository, eventPublisher,
                new AffiliateMetrics(new SimpleMeterRegistry()));
        Campaign campaign = new Campaign();
        campaign.setId(31L);
        campaign.setStartDate(LocalDate.now());
        campaign.setEndDate(LocalDate.now().plusDays(5));
        campaign.activate(LocalDate.now());
        when(repository.findByIdForUpdate(31L)).thenReturn(Optional.of(campaign));

        listener.on(new BudgetEpuise(31L, BigDecimal.ZERO));

        verify(repository).save(campaign);
        verify(eventPublisher).publishEvent(new CampaignUnavailable(31L, "PAUSED"));
        org.assertj.core.api.Assertions.assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.PAUSED);
    }

    @Test
    void doesNotChangeCampaignThatIsAlreadyPaused() {
        CampaignRepository repository = mock(CampaignRepository.class);
        ApplicationEventPublisher eventPublisher = mock(ApplicationEventPublisher.class);
        BudgetEpuiseListener listener = new BudgetEpuiseListener(repository, eventPublisher,
                new AffiliateMetrics(new SimpleMeterRegistry()));
        Campaign campaign = new Campaign();
        campaign.setStartDate(LocalDate.now());
        campaign.setEndDate(LocalDate.now().plusDays(5));
        campaign.activate(LocalDate.now());
        campaign.pause();
        when(repository.findByIdForUpdate(31L)).thenReturn(Optional.of(campaign));

        listener.on(new BudgetEpuise(31L, BigDecimal.ZERO));

        verify(repository, never()).save(any());
        verify(eventPublisher, never()).publishEvent(any());
    }
}
