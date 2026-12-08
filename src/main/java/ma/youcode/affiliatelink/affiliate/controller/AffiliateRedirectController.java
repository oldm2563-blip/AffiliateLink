package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.AffiliateRedirectResult;
import ma.youcode.affiliatelink.affiliate.service.AffiliateRedirectService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequiredArgsConstructor
public class AffiliateRedirectController {
    private final AffiliateRedirectService redirectService;

    @GetMapping("/r/{affiliateCode}")
    public ResponseEntity<Void> redirect(
            @PathVariable String affiliateCode,
            HttpServletRequest request) {
        AffiliateRedirectResult result = redirectService
                .recordClickAndGetDestination(affiliateCode, request.getRemoteAddr());
        var destination = UriComponentsBuilder.fromUriString(result.landingUrl())
                .queryParam("aff_click_id", result.clickId())
                .build(true)
                .toUri();
        return ResponseEntity.status(HttpStatus.FOUND).location(destination).build();
    }
}
