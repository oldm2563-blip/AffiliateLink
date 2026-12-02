package ma.youcode.affiliatelink.offre.dto;

import ma.youcode.affiliatelink.offre.entities.Offre;
import ma.youcode.affiliatelink.offre.entities.Tag;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.Set;
import java.util.stream.Collectors;

@Mapper(componentModel = "spring", uses = CampaignMapper.class)
public interface OffreMapper {

    @Mapping(target = "campaigns", ignore = true)
    OffreResponseDTO toResponse(Offre offre);

    OffreResponseDTO toDetailResponse(Offre offre);

    default Set<String> mapTags(Set<Tag> tags) {
        return tags.stream().map(Tag::getName).collect(Collectors.toSet());
    }
}
