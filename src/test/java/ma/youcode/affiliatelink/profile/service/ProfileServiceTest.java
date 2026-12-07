package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.profile.dto.request.UpdateProfileStatusRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.ProfileStatusResponseDTO;
import ma.youcode.affiliatelink.profile.entities.Advertiser;
import ma.youcode.affiliatelink.profile.enums.Status;
import ma.youcode.affiliatelink.profile.event.ProfileSuspended;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private ProfileRepository profileRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private ProfileService profileService;

    private Advertiser advertiser() {
        Advertiser advertiser = Advertiser.builder().email("ads@acme.com").build();
        advertiser.setId(1L);
        return advertiser;
    }

    @Test
    void newProfile_hasStatusPending() {
        // Given / When
        Advertiser advertiser = advertiser();

        // Then
        assertThat(advertiser.getStatus()).isEqualTo(Status.PENDING);
    }

    @Test
    void updateStatus_toSuspended_publishesProfileSuspended() {
        // Given
        when(profileRepository.findById(1L)).thenReturn(Optional.of(advertiser()));

        // When
        ProfileStatusResponseDTO result =
                profileService.updateStatus(1L, new UpdateProfileStatusRequestDTO(Status.SUSPENDED));

        // Then
        assertThat(result.status()).isEqualTo(Status.SUSPENDED);
        verify(eventPublisher).publishEvent(new ProfileSuspended(1L));
    }

    @Test
    void updateStatus_toActive_publishesNoEvent() {
        // Given
        when(profileRepository.findById(1L)).thenReturn(Optional.of(advertiser()));

        // When
        ProfileStatusResponseDTO result =
                profileService.updateStatus(1L, new UpdateProfileStatusRequestDTO(Status.ACTIVE));

        // Then
        assertThat(result.status()).isEqualTo(Status.ACTIVE);
        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    @Test
    void updateStatus_throwsNotFound_whenProfileDoesNotExist() {
        // Given
        when(profileRepository.findById(99L)).thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> profileService.updateStatus(99L, new UpdateProfileStatusRequestDTO(Status.ACTIVE)))
                .isInstanceOf(ResourcesNotFoundException.class);
    }
}
