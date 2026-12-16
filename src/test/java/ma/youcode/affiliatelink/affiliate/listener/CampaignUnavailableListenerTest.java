package ma.youcode.affiliatelink.affiliate.listener;

import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.common.events.CampaignUnavailable;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class CampaignUnavailableListenerTest {
    @Test
    void deactivatesAllParticipationsForUnavailableCampaign() {
        ParticipationRepository repository = mock(ParticipationRepository.class);
        CampaignUnavailableListener listener = new CampaignUnavailableListener(repository);

        listener.on(new CampaignUnavailable(31L, "PAUSED"));

        verify(repository).deactivateByCampaignId(31L);
    }
}
