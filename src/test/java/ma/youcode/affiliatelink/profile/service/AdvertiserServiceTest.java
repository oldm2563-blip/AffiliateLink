package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.common.exceptions.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.profile.dto.request.CreateAdvertiserRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.entities.Advertiser;
import ma.youcode.affiliatelink.profile.enums.Status;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdvertiserServiceTest {

    @Mock
    private AdvertiserRepository advertiserRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    // AdvertiserServiceImpl2 is the @Primary implementation used by the application
    @InjectMocks
    private AdvertiserServiceImpl advertiserService;

    private final CreateAdvertiserRequestDTO request =
            new CreateAdvertiserRequestDTO(
            "ads@acme.com",
                    "TestPassword123!",
                    "Acme",
                    "Tech",
                    "https://acme.com"
            );

    @Test
    void createAdvertiser_createsProfileWithStatusPending() {
        // Given
        when(advertiserRepository.existsByEmail("ads@acme.com")).thenReturn(false);
        when(advertiserRepository.save(any(Advertiser.class))).thenAnswer(inv -> inv.getArgument(0));

        // When
        AdvertiserResponseDTO result = advertiserService.createAdvertiser(request);

        // Then
        assertThat(result.status()).isEqualTo(Status.PENDING);
        assertThat(result.email()).isEqualTo("ads@acme.com");
    }

    @Test
    void createAdvertiser_throwsAndSavesNothing_whenEmailAlreadyUsed() {
        // Given
        when(advertiserRepository.existsByEmail("ads@acme.com")).thenReturn(true);

        // When / Then
        assertThatThrownBy(() -> advertiserService.createAdvertiser(request))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verify(advertiserRepository, never()).save(any());
    }

    @Test
    void getAdvertiserById_throwsNotFound_whenIdDoesNotExist() {
        // Given
        when(advertiserRepository.findById(99L)).thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> advertiserService.getAdvertiserById(99L))
                .isInstanceOf(ResourcesNotFoundException.class);
    }
}
