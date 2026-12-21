package ma.youcode.affiliatelink.affiliate.service;

import io.micrometer.core.instrument.Timer;
import io.micrometer.observation.Observation;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.affiliate.dto.CommissionResponse;
import ma.youcode.affiliatelink.affiliate.dto.PostbackRequest;
import ma.youcode.affiliatelink.affiliate.dto.PostbackResponse;
import ma.youcode.affiliatelink.affiliate.entity.AffiliateClick;
import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;
import ma.youcode.affiliatelink.affiliate.observability.PostbackObservations;
import ma.youcode.affiliatelink.affiliate.repository.AffiliateClickRepository;
import ma.youcode.affiliatelink.affiliate.repository.ConversionRepository;
import ma.youcode.affiliatelink.common.config.AffiliateBusinessProperties;
import ma.youcode.affiliatelink.common.exceptions.BudgetEpuiseException;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics.ResultatPostback;
import ma.youcode.affiliatelink.common.observability.RaisonRefus;
import ma.youcode.affiliatelink.offre.CampaignInfo;
import ma.youcode.affiliatelink.offre.OfferApi;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostbackService {
    private final ConversionRepository conversionRepository;
    private final AffiliateClickRepository clickRepository;
    private final OfferApi offerApi;
    private final CommissionService commissionService;
    private final AffiliateBusinessProperties businessProperties;
    private final AffiliateMetrics metrics;
    private final PostbackObservations observations;

    @Transactional
    public PostbackResponse declare(Long advertiserId, PostbackRequest request) {
        Timer.Sample timer = metrics.demarrerPostback();
        Observation observation = observations.startPostback(request.clickId());
        ResultatPostback resultat = null;
        RaisonRefus raison = RaisonRefus.AUCUNE;

        try (Observation.Scope ignored = observation.openScope()) {
            PostbackResponse response = declareConversion(advertiserId, request);
            resultat = response.created() ? ResultatPostback.ACCEPTE : ResultatPostback.DOUBLON;
            log.info("Postback processed: resultat={}", resultat.name().toLowerCase(Locale.ROOT));
            return response;
        } catch (ResourcesNotFoundException | AccessDeniedException | BusinessRuleException exception) {
            resultat = ResultatPostback.REFUSE;
            raison = raisonRefus(exception);
            log.warn("Postback refused: raison={}", raison);
            observation.error(exception);
            throw exception;
        } catch (RuntimeException exception) {
            // Technical failure (not a business refusal): visible as an error on the trace and as
            // HTTP 5xx in http.server.requests, but not counted in affiliate.postbacks.
            log.error("Postback failed: error={}", exception.getClass().getSimpleName());
            observation.error(exception);
            throw exception;
        } finally {
            if (resultat != null) {
                metrics.postback(timer, resultat, raison);
                observations.tagResult(observation, resultat, raison);
            }
            observation.stop();
        }
    }

    /** Links each refusal exception to its {@link RaisonRefus}. */
    static RaisonRefus raisonRefus(RuntimeException exception) {
        if (exception instanceof PostbackRefusedException refused) return refused.raison();
        if (exception instanceof BudgetEpuiseException) return RaisonRefus.BUDGET_EPUISE;
        if (exception instanceof ResourcesNotFoundException) return RaisonRefus.CLIC_INCONNU;
        if (exception instanceof AccessDeniedException) return RaisonRefus.AUTRE_MARQUE;
        // Remaining business rules (inactive campaign, amount the campaign cannot pay):
        // the campaign cannot pay this conversion.
        return RaisonRefus.TYPE_INCOMPATIBLE;
    }

    private PostbackResponse declareConversion(Long advertiserId, PostbackRequest request) {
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

        CampaignInfo campaign;
        Observation offerLookup = observations.startCampaignLookup();
        try (Observation.Scope ignored = offerLookup.openScope()) {
            campaign = offerApi.getCampaign(click.getParticipation().getCampaignId())
                    .orElseThrow(() -> new ResourcesNotFoundException("Campaign not found"));
        } finally {
            offerLookup.stop();
        }

        if (!campaign.advertiserId().equals(advertiserId)) {
            throw new AccessDeniedException("You can only declare conversions for your campaigns");
        }

        if (click.getClickedAt().isBefore(LocalDateTime.now().minus(businessProperties.attributionWindow()))) {
            throw new PostbackRefusedException(RaisonRefus.FENETRE_DEPASSEE, "Attribution window has expired");
        }

        boolean compatible = switch (campaign.payoutModel()) {
            case "CPL" -> request.conversionType() == ConversionType.SIGNUP;
            case "CPA_FIXED", "CPA_PERCENT", "CPA" ->
                    request.conversionType() == ConversionType.SALE;
            default -> false;
        };
        if (!compatible) {
            throw new PostbackRefusedException(RaisonRefus.TYPE_INCOMPATIBLE,
                    "Conversion type does not match campaign payout model");
        }

        Conversion conversion = new Conversion();
        conversion.setClick(click);
        conversion.setAdvertiserId(advertiserId);
        conversion.setOrderNumber(request.orderNumber());
        conversion.setConversionType(request.conversionType());
        conversion.setSaleAmount(request.saleAmount());
        conversion = conversionRepository.save(conversion);
        CommissionResponse commission;
        java.math.BigDecimal remainingBudget;
        Observation budgetOperation = observations.startBudgetOperation();
        try (Observation.Scope ignored = budgetOperation.openScope()) {
            commission = commissionService.createForConversion(conversion, campaign);
            remainingBudget = commissionService.remainingBudget(campaign.id());
        } finally {
            budgetOperation.stop();
        }
        return new PostbackResponse(conversion.getId(), true, commission.id(), commission.amount(),
                commission.status(), remainingBudget);
    }
}
