package ma.youcode.affiliatelink.affiliate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.validation.constraints.DecimalMin;
import java.math.BigDecimal;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;

public record PostbackRequest(
        @NotBlank @Size(max = 36) String clickId,
        @NotBlank @Size(max = 120) String orderNumber,
        @NotNull ConversionType conversionType,
        @DecimalMin(value = "0.01") BigDecimal saleAmount
) {
    public PostbackRequest(String clickId, String orderNumber, ConversionType conversionType) {
        this(clickId, orderNumber, conversionType, null);
    }
}
