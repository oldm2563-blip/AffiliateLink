package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.CommissionResponse;
import ma.youcode.affiliatelink.affiliate.dto.RefuseCommissionRequest;
import ma.youcode.affiliatelink.affiliate.service.CommissionService;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/affiliate/commissions")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADVERTISER')")
public class CommissionController {
    private final CommissionService commissionService;

    @PatchMapping("/{commissionId}/validate")
    public CommissionResponse validate(@PathVariable Long commissionId,
                                       @AuthenticationPrincipal CurrentUser user) {
        return commissionService.validate(commissionId, user.profileId());
    }

    @PatchMapping("/{commissionId}/refuse")
    public CommissionResponse refuse(@PathVariable Long commissionId,
                                     @Valid @RequestBody RefuseCommissionRequest request,
                                     @AuthenticationPrincipal CurrentUser user) {
        return commissionService.refuse(commissionId, user.profileId(), request.reason());
    }
}
