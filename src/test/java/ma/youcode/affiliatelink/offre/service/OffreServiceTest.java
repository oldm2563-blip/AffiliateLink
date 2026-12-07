package ma.youcode.affiliatelink.offre.service;

import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.offre.dto.CreateOffreRequestDTO;
import ma.youcode.affiliatelink.offre.dto.OffreMapper;
import ma.youcode.affiliatelink.offre.dto.OffreResponseDTO;
import ma.youcode.affiliatelink.offre.entities.Offre;
import ma.youcode.affiliatelink.offre.entities.Tag;
import ma.youcode.affiliatelink.offre.enums.Niche;
import ma.youcode.affiliatelink.offre.repository.OffreRepository;
import ma.youcode.affiliatelink.offre.repository.TagRepository;
import ma.youcode.affiliatelink.profile.ProfileApi;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OffreServiceTest {

    @Mock
    private OffreRepository offreRepository;
    @Mock
    private TagRepository tagRepository;
    @Mock
    private ProfileApi profileApi;
    @Mock
    private OffreMapper offreMapper;

    @InjectMocks
    private OffreService offreService;

    private CreateOffreRequestDTO request(Set<String> tags) {
        return new CreateOffreRequestDTO("Title", "Description", "https://shop.com", Niche.TECH, tags);
    }

    @Test
    void getOffre() {
        Offre offre = new Offre();
        offre.setId(1L);
        offre.setTitle("hhaha");

        OffreResponseDTO dto = new OffreResponseDTO(
                1L,
                1L,
                "hhaha",
                "gshgs",
                "gsggsgs",
                Niche.BEAUTY,
                LocalDateTime.now(),
                null,
                null
        );

        when(offreRepository.findById(1L)).thenReturn(Optional.of(offre));
        when(offreMapper.toDetailResponse(offre)).thenReturn(dto);

        offreService.getOffreById(1L);

        assertThat(offre.getTitle() == dto.title());
    }

    private Offre createOffreAndGetSavedEntity(Set<String> tags) {
        when(profileApi.advertiserExists(1L)).thenReturn(true);
        when(profileApi.isActiveAdvertiser(1L)).thenReturn(true);
        when(offreRepository.save(any(Offre.class))).thenAnswer(inv -> inv.getArgument(0));

        offreService.createOffre(1L, request(tags));

        ArgumentCaptor<Offre> captor = ArgumentCaptor.forClass(Offre.class);
        verify(offreRepository).save(captor.capture());
        return captor.getValue();
    }

    // ---------- advertiser rules ----------

    @Test
    void createOffre_throwsNotFound_whenAdvertiserDoesNotExist() {
        // Given
        when(profileApi.advertiserExists(1L)).thenReturn(false);

        // When / Then
        assertThatThrownBy(() -> offreService.createOffre(1L, request(Set.of())))
                .isInstanceOf(ResourcesNotFoundException.class);
        verify(offreRepository, never()).save(any());
    }

    @Test
    void createOffre_throwsBusinessRule_whenAdvertiserIsNotActive() {
        // Given
        when(profileApi.advertiserExists(1L)).thenReturn(true);
        when(profileApi.isActiveAdvertiser(1L)).thenReturn(false);

        // When / Then
        assertThatThrownBy(() -> offreService.createOffre(1L, request(Set.of())))
                .isInstanceOf(BusinessRuleException.class);
        verify(offreRepository, never()).save(any());
    }

    // ---------- tags ----------

    @Test
    void createOffre_savesTagsInLowercaseWithoutDuplicates() {
        // Given
        when(tagRepository.save(any(Tag.class))).thenAnswer(inv -> inv.getArgument(0));

        // When
        Offre saved = createOffreAndGetSavedEntity(Set.of("Java", "JAVA", " java ", "Spring"));

        // Then
        assertThat(saved.getTags()).extracting(Tag::getName)
                .containsExactlyInAnyOrder("java", "spring");
        verify(tagRepository, times(2)).save(any(Tag.class));
    }

    @Test
    void createOffre_reusesAnExistingTag() {
        // Given
        Tag existing = new Tag();
        existing.setName("java");
        when(tagRepository.findByNameIgnoreCase("java")).thenReturn(Optional.of(existing));

        // When
        Offre saved = createOffreAndGetSavedEntity(Set.of("Java"));

        // Then
        assertThat(saved.getTags()).containsExactly(existing);
        verify(tagRepository, never()).save(any(Tag.class));
    }

    // ---------- search ----------

    @Test
    void searchOffres_passesAllCriteriaToTheRepository() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        when(offreRepository.searchOffres(Niche.TECH, 1L, "java", "phone", pageable))
                .thenReturn(new PageImpl<>(List.of()));

        // When
        offreService.searchOffres(Niche.TECH, 1L, "java", "phone", pageable);

        // Then
        verify(offreRepository).searchOffres(Niche.TECH, 1L, "java", "phone", pageable);
    }

    @Test
    void searchOffres_acceptsNoCriteria() {
        // Given
        Pageable pageable = PageRequest.of(0, 10);
        when(offreRepository.searchOffres(null, null, null, null, pageable))
                .thenReturn(new PageImpl<>(List.of()));

        // When
        var result = offreService.searchOffres(null, null, null, null, pageable);

        // Then
        assertThat(result).isEmpty();
    }
}
