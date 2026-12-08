package ma.youcode.affiliatelink.affiliate.dto;

public record AffiliateRedirectResult(
        String landingUrl,
        String clickId,
        boolean billable
) {}
