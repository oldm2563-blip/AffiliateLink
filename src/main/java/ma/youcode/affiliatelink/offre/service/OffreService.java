
package ma.youcode.affiliatelink.offre.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.common.exceptions.ValidationException;
import ma.youcode.affiliatelink.offre.dto.CreateOffreRequestDTO;
import ma.youcode.affiliatelink.offre.dto.OffreMapper;
import ma.youcode.affiliatelink.offre.dto.OffreResponseDTO;
import ma.youcode.affiliatelink.offre.entities.Offre;
import ma.youcode.affiliatelink.offre.entities.Tag;
import ma.youcode.affiliatelink.offre.enums.Niche;
import ma.youcode.affiliatelink.offre.repository.OffreRepository;
import ma.youcode.affiliatelink.offre.repository.TagRepository;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.profile.security.CustomUserDetails;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OffreService {

    private final OffreRepository offreRepository;
    private final TagRepository tagRepository;
    private final ProfileApi profileApi;
    private final OffreMapper offreMapper;

    @Transactional
    public OffreResponseDTO createOffre(
            CustomUserDetails user,
            CreateOffreRequestDTO request) {

        Long advertiserId = user.getId();

        if (!profileApi.advertiserExists(advertiserId)) {
            throw new ResourcesNotFoundException(
                    "Advertiser not found with id: " + advertiserId);
        }

        if (!profileApi.isActiveAdvertiser(advertiserId)) {
            log.warn("Offer creation refused: advertiser {} is not active",
                    advertiserId);
            throw new BusinessRuleException("Advertiser is not active");
        }

        Offre offre = new Offre();
        offre.setAdvertiserId(advertiserId);
        applyRequest(offre, request);

        Offre saved = offreRepository.save(offre);

        log.info("Offer {} created by advertiser {}",
                saved.getId(), advertiserId);

        return offreMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public OffreResponseDTO getOffreById(Long id) {
        Offre offre = findOffer(id);
        return offreMapper.toDetailResponse(offre);
    }

    @Transactional
    public OffreResponseDTO updateOffre(
            Long id,
            CustomUserDetails user,
            CreateOffreRequestDTO request) {

        Offre offre = findOffer(id);

        if (!isAdmin(user) &&
                !offre.getAdvertiserId().equals(user.getId())) {
            log.warn("Offer {} update refused for user {}",
                    id, user.getId());

            throw new BusinessRuleException(
                    "You can only update your own offers.");
        }

        applyRequest(offre, request);

        Offre saved = offreRepository.save(offre);

        log.info("Offer {} updated by user {}", saved.getId(), user.getId());

        return offreMapper.toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<OffreResponseDTO> searchOffres(
            Niche niche,
            Long advertiserId,
            String tag,
            String keyword,
            Pageable pageable) {

        return offreRepository
                .searchOffres(niche, advertiserId, tag, keyword, pageable)
                .map(offreMapper::toResponse);
    }

    private Offre findOffer(Long id) {
        return offreRepository.findById(id)
                .orElseThrow(() -> new ResourcesNotFoundException(
                        "Offer not found with id: " + id));
    }

    private void applyRequest(
            Offre offre,
            CreateOffreRequestDTO request) {

        offre.setTitle(request.title().trim());
        offre.setDescription(request.description().trim());
        offre.setLandingUrl(request.landingUrl().trim());
        offre.setNiche(request.niche());

        Set<Tag> tags = request.tags() == null
                ? Set.of()
                : request.tags().stream()
                .map(String::trim)
                .map(name -> name.toLowerCase(Locale.ROOT))
                .filter(name -> !name.isEmpty())
                .distinct()
                .map(this::findOrCreateTag)
                .collect(Collectors.toSet());

        offre.setTags(tags);
    }

    private Tag findOrCreateTag(String name) {
        return tagRepository.findByNameIgnoreCase(name)
                .orElseGet(() -> {
                    Tag tag = new Tag();
                    tag.setName(name);
                    return tagRepository.save(tag);
                });
    }

    private boolean isAdmin(CustomUserDetails user) {
        return user.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .anyMatch("ROLE_ADMIN"::equals);
    }
}
