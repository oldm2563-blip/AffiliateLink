package ma.youcode.affiliatelink.affiliate.controller;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.AdvertiserDashboardItem;
import ma.youcode.affiliatelink.affiliate.dto.PublisherDashboardItem;
import ma.youcode.affiliatelink.affiliate.service.DashboardService;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/affiliate/dashboard")
@RequiredArgsConstructor
public class DashboardController {
    private final DashboardService dashboardService;

    @GetMapping("/publisher")
    @PreAuthorize("hasRole('PUBLISHER')")
    public Page<PublisherDashboardItem> publisherDashboard(
            @AuthenticationPrincipal CurrentUser user,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return dashboardService.publisherDashboard(user.profileId(), pageable);
    }

    @GetMapping("/advertiser")
    @PreAuthorize("hasRole('ADVERTISER')")
    public Page<AdvertiserDashboardItem> advertiserDashboard(
            @AuthenticationPrincipal CurrentUser user,
            @PageableDefault(size = 20, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
        return dashboardService.advertiserDashboard(user.profileId(), pageable);
    }
}
