package ma.youcode.affiliatelink.affiliate.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.affiliate.dto.PostbackRequest;
import ma.youcode.affiliatelink.affiliate.dto.PostbackResponse;
import ma.youcode.affiliatelink.affiliate.entity.AffiliateClick;
import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.dto.CommissionResponse;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;
import ma.youcode.affiliatelink.affiliate.repository.AffiliateClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.offre.CampaignInfo;
import ma.youcode.affiliatelink.offre.OfferApi;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class PostbackService {
    private final ConversionRepository conversionRepository;
    private final AffiliateClickRepository clickRepository;
    private final OfferApi offerApi;
    private final CommissionService commissionService;

    @Transactional
    public PostbackResponse declare(Long advertiserId, PostbackRequest request) {
        // Idempotency check comes first so retries never create another conversion.
        var previous = conversionRepository.findByAdvertiserIdAndOrderNumber(
                advertiserId, request.orderNumber());
        if (previous.isPresent()) {
            Conversion conversion = previous.get();
            CommissionResponse commission = commissionService.findForConversion(conversion.getId());
            return new PostbackResponse(conversion.getId(), false,
                    commission == null ? null : commission.id(), commission == null ? null : commission.amount(),
                    commission == null ? null : commission.status(), null);
        }

        AffiliateClick click = clickRepository.findByClickId(request.clickId())
                .orElseThrow(() -> new ResourcesNotFoundException("Click not found"));

        CampaignInfo campaign = offerApi.getCampaign(
                        click.getParticipation().getCampaignId())
                .orElseThrow(() -> new ResourcesNotFoundException("Campaign not found"));

        if (!campaign.advertiserId().equals(advertiserId)) {
            throw new AccessDeniedException("You can only declare conversions for your campaigns");
        }

        if (click.getClickedAt().isBefore(LocalDateTime.now().minusDays(30))) {
            throw new BusinessRuleException("Attribution window has expired");
        }

        boolean compatible = switch (campaign.payoutModel()) {
            case "CPL" -> request.conversionType() == ConversionType.SIGNUP;
            case "CPA_FIXED", "CPA_PERCENT", "CPA" ->
                    request.conversionType() == ConversionType.SALE;
            default -> false;
        };
        if (!compatible) {
            throw new BusinessRuleException("Conversion type does not match campaign payout model");
        }

        Conversion conversion = new Conversion();
        conversion.setClick(click);
        conversion.setAdvertiserId(advertiserId);
        conversion.setOrderNumber(request.orderNumber());
        conversion.setConversionType(request.conversionType());
        conversion.setSaleAmount(request.saleAmount());
        conversion = conversionRepository.save(conversion);
        CommissionResponse commission = commissionService.createForConversion(conversion, campaign);
        return new PostbackResponse(conversion.getId(), true, commission.id(), commission.amount(),
                commission.status(), commissionService.remainingBudget(campaign.id()));
    }
}
