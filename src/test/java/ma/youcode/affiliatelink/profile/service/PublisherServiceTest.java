package ma.youcode.affiliatelink.profile.service;

import ma.youcode.affiliatelink.common.exceptions.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.profile.dto.request.CreatePublisherRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.entities.Publisher;
import ma.youcode.affiliatelink.profile.enums.Niche;
import ma.youcode.affiliatelink.profile.enums.Status;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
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
class PublisherServiceTest {

    @Mock
    private PublisherRepository publisherRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private PublisherService publisherService;

    private final CreatePublisherRequestDTO request =
            new CreatePublisherRequestDTO(
                    "pub@mail.com",
                    "TestPassword123!",
                    "Sara",
                    "Alami",
                    Niche.TECH,
                    "My bio",
                    "Morocco"
            );
    @Test
    void createPublisher_createsProfileWithStatusPending() {
        // Given
        when(publisherRepository.existsByEmail("pub@mail.com")).thenReturn(false);
        when(publisherRepository.save(any(Publisher.class))).thenAnswer(inv -> inv.getArgument(0));

        // When
        PublisherResponseDTO result = publisherService.createPublisher(request);

        // Then
        assertThat(result.status()).isEqualTo(Status.PENDING);
    }

    @Test
    void createPublisher_throwsAndSavesNothing_whenEmailAlreadyUsed() {
        // Given
        when(publisherRepository.existsByEmail("pub@mail.com")).thenReturn(true);

        // When / Then
        assertThatThrownBy(() -> publisherService.createPublisher(request))
                .isInstanceOf(EmailAlreadyExistsException.class);
        verify(publisherRepository, never()).save(any());
    }

    @Test
    void getPublisherById_throwsNotFound_whenIdDoesNotExist() {
        // Given
        when(publisherRepository.findById(99L)).thenReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> publisherService.getPublisherById(99L))
                .isInstanceOf(ResourcesNotFoundException.class);
    }
}
