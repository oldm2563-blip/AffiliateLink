package ma.youcode.affiliatelink.security.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record RegisterAdvertiserReqDto(
        @NotBlank @Email @Size(max = 255) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotBlank @Size(min = 2, max = 150) String companyName,
        @NotBlank @Size(max = 100) String sector,
        @NotBlank @Size(max = 255)
        @Pattern(regexp = "^(https?://)?([\\w-]+\\.)+[\\w-]{2,}(/\\S*)?$") String website
) {
}
