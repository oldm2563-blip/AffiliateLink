package ma.youcode.affiliatelink.profile.dto.response;

public record AuthResponseDTO(
        String accessToken,
        String refreshToken,
        String tokenType
) {}