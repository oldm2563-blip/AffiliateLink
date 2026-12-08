package ma.youcode.affiliatelink.affiliate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;

public record PostbackRequest(
        @NotBlank @Size(max = 36) String clickId,
        @NotBlank @Size(max = 120) String orderNumber,
        @NotNull ConversionType conversionType
) {}
