package ma.youcode.affiliatelink.affiliate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.PostbackRequest;
import ma.youcode.affiliatelink.affiliate.dto.PostbackResponse;
import ma.youcode.affiliatelink.affiliate.service.PostbackService;
import ma.youcode.affiliatelink.profile.security.CustomUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/affiliate/postbacks")
@RequiredArgsConstructor
public class PostbackController {
    private final PostbackService postbackService;

    @PostMapping
    @PreAuthorize("hasRole('ADVERTISER')")
    public ResponseEntity<PostbackResponse> declare(
            @Valid @RequestBody PostbackRequest request,
            @AuthenticationPrincipal CustomUserDetails user) {
        PostbackResponse response = postbackService.declare(user.getId(), request);
        return ResponseEntity.status(response.created() ? HttpStatus.CREATED : HttpStatus.OK)
                .body(response);
    }
}
