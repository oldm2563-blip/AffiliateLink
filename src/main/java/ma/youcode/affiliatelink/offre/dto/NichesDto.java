package ma.youcode.affiliatelink.offre.dto;

import ma.youcode.affiliatelink.offre.enums.Niche;

public record NichesDto(
        Niche niche,
        Integer ammount
) {
}
