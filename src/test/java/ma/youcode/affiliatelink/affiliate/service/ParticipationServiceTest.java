
package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.repository.ParticipationRepository;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.offre.CampaignInfo;
import ma.youcode.affiliatelink.offre.OfferApi;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.entities.Publisher;
import ma.youcode.affiliatelink.profile.security.CustomUserDetails;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ParticipationServiceTest {

    @Mock
    private ParticipationRepository participationRepository;

    @Mock
    private OfferApi offerApi;

    @Mock
    private ProfileApi profileApi;

    @InjectMocks
    private ParticipationService participationService;

    @BeforeEach
    void setUp() {
        when(profileApi.isActivePublisher(10L)).thenReturn(true);
    }

    private CustomUserDetails publisherUser() {
        Publisher publisher = new Publisher();
        publisher.setId(10L);
        return new CustomUserDetails(publisher);
    }

    private CampaignInfo activeCampaign() {
        return new CampaignInfo(
                20L,
                1L,
                5L,
                "Test Campaign",
                LocalDate.now(),
                LocalDate.now().plusDays(30),
                new BigDecimal("1000"),
                "FIXED",
                new BigDecimal("10"),
                "ACTIVE",
                "https://example.test/landing"
        );
    }

    @Test
    void shouldJoinActiveCampaignSuccessfully() {
        CustomUserDetails user = publisherUser();

        when(offerApi.getCampaign(20L))
                .thenReturn(Optional.of(activeCampaign()));

        when(participationRepository.existsByPublisherIdAndCampaignId(10L, 20L))
                .thenReturn(false);

        when(participationRepository.save(any(Participation.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Participation result = participationService.joinCampaign(20L, user);

        assertEquals(10L, result.getPublisherId());
        assertEquals(20L, result.getCampaignId());
        assertNotNull(result.getAffiliateCode());

        assertDoesNotThrow(() -> UUID.fromString(result.getAffiliateCode()));

        verify(participationRepository).save(any(Participation.class));
    }

    @Test
    void shouldRejectDuplicateParticipation() {
        CustomUserDetails user = publisherUser();

        when(offerApi.getCampaign(20L))
                .thenReturn(Optional.of(activeCampaign()));

        when(participationRepository.existsByPublisherIdAndCampaignId(10L, 20L))
                .thenReturn(true);

        assertThrows(
                BusinessRuleException.class,
                () -> participationService.joinCampaign(20L, user)
        );

        verify(participationRepository, never()).save(any());
    }

    @Test
    void shouldRejectInactiveCampaign() {
        CustomUserDetails user = publisherUser();

        CampaignInfo inactiveCampaign = new CampaignInfo(
                20L,
                1L,
                5L,
                "Inactive Campaign",
                LocalDate.now(),
                LocalDate.now().plusDays(30),
                new BigDecimal("1000"),
                "FIXED",
                new BigDecimal("10"),
                "PAUSED",
                "https://example.test/landing"
        );

        when(offerApi.getCampaign(20L))
                .thenReturn(Optional.of(inactiveCampaign));

        assertThrows(
                BusinessRuleException.class,
                () -> participationService.joinCampaign(20L, user)
        );

        verify(participationRepository, never())
                .existsByPublisherIdAndCampaignId(any(), any());

        verify(participationRepository, never()).save(any());
    }

    @Test
    void shouldThrowWhenCampaignDoesNotExist() {
        CustomUserDetails user = publisherUser();

        when(offerApi.getCampaign(20L))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourcesNotFoundException.class,
                () -> participationService.joinCampaign(20L, user)
        );

        verify(participationRepository, never()).save(any());
    }
}
