package ma.youcode.affiliatelink.affiliate.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RefuseCommissionRequest(@NotBlank @Size(max = 500) String reason) {}
