package ma.youcode.affiliatelink.affiliate.controller;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.service.ParticipationService;
import ma.youcode.affiliatelink.profile.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/affiliate/participations")
@RequiredArgsConstructor
public class ParticipationController {

    private final ParticipationService participationService;

    @PostMapping("/{campaignId}")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('PUBLISHER')")
    public Participation joinCampaign(
            @PathVariable Long campaignId,
            @AuthenticationPrincipal CustomUserDetails user) {

        return participationService.joinCampaign(campaignId, user);
    }
}