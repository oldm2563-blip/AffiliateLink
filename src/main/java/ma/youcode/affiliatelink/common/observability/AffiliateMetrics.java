package ma.youcode.affiliatelink.common.observability;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Business metrics of the platform (US5). Every tag has a small, fixed set of values:
 * no clickId, order number, user id or campaign id is ever used as a tag.
 */
@Component
public class AffiliateMetrics {

    public static final String CLICS = "affiliate.clics";
    public static final String POSTBACKS = "affiliate.postbacks";
    public static final String POSTBACKS_LIMITES = "affiliate.postbacks.limites";
    public static final String COMMISSIONS = "affiliate.commissions";
    public static final String COMMISSIONS_DECISIONS = "affiliate.commissions.decisions";
    public static final String CAMPAGNES_PAUSES = "affiliate.campagnes.pauses";

    public enum ResultatPostback { ACCEPTE, DOUBLON, REFUSE }

    public enum DecisionCommission { VALIDEE, REFUSEE }

    public enum CausePause { BUDGET_EPUISE, ADVERTISER_SUSPENDU }

    private final MeterRegistry registry;

    public AffiliateMetrics(MeterRegistry registry) {
        this.registry = registry;
    }

    /** One click recorded on an affiliate link. */
    public void clic(boolean facturable) {
        Counter.builder(CLICS)
                .description("Clicks recorded on affiliate links")
                .tag("facturable", Boolean.toString(facturable))
                .register(registry)
                .increment();
    }

    public Timer.Sample demarrerPostback() {
        return Timer.start(registry);
    }

    /** One processed postback: counts it and measures its duration. */
    public void postback(Timer.Sample sample, ResultatPostback resultat, RaisonRefus raison) {
        sample.stop(Timer.builder(POSTBACKS)
                .description("Advertiser postbacks by result and refusal reason")
                .tag("resultat", tagValue(resultat))
                .tag("raison", raison.name())
                .register(registry));
    }

    /** One postback rejected by the per-advertiser rate limiter (HTTP 429). */
    public void postbackLimite() {
        Counter.builder(POSTBACKS_LIMITES)
                .description("Postbacks rejected by the rate limiter")
                .register(registry)
                .increment();
    }

    /** One commission created. CPA_FIXED and CPA_PERCENT are both reported as CPA. */
    public void commission(String payoutModel) {
        Counter.builder(COMMISSIONS)
                .description("Commissions created by payout model")
                .tag("modele", modele(payoutModel))
                .register(registry)
                .increment();
    }

    public void decision(DecisionCommission decision) {
        Counter.builder(COMMISSIONS_DECISIONS)
                .description("Commission reviews by advertisers")
                .tag("decision", tagValue(decision))
                .register(registry)
                .increment();
    }

    public void pauses(CausePause cause, int campagnes) {
        if (campagnes <= 0) return;
        Counter.builder(CAMPAGNES_PAUSES)
                .description("Campaigns paused automatically")
                .tag("cause", tagValue(cause))
                .register(registry)
                .increment(campagnes);
    }

    static String modele(String payoutModel) {
        if (payoutModel == null) return "AUTRE";
        String model = payoutModel.toUpperCase(Locale.ROOT);
        if (model.startsWith("CPA")) return "CPA";
        if (model.equals("CPC") || model.equals("CPL")) return model;
        return "AUTRE";
    }

    private static String tagValue(Enum<?> value) {
        return value.name().toLowerCase(Locale.ROOT);
    }
}
