package ma.youcode.affiliatelink.security.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.youcode.affiliatelink.profile.enums.Niche;

public record RegisterPublisherReqDto(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(max = 100) String firstName,
        @NotBlank @Size(max = 100) String lastName,
        @NotNull Niche niche,
        @NotBlank @Size(max = 500) String bio,
        @NotBlank @Size(max = 100) String country
) {
}
