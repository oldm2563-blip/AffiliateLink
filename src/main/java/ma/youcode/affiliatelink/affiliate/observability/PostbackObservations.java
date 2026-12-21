package ma.youcode.affiliatelink.affiliate.observability;

import io.micrometer.common.KeyValue;
import io.micrometer.observation.Observation;
import io.micrometer.observation.ObservationRegistry;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics.ResultatPostback;
import ma.youcode.affiliatelink.common.observability.RaisonRefus;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Spans of the postback flow (US6). The clickId is a high-cardinality key: it goes on the
 * trace only, never on a metric. {@code resultat} and {@code raison} are low-cardinality keys.
 */
@Component
public class PostbackObservations {

    public static final String POSTBACK = "affiliate.postback.traitement";

    private final ObservationRegistry observationRegistry;

    public PostbackObservations(ObservationRegistry observationRegistry) {
        this.observationRegistry = observationRegistry;
    }

    public Observation startPostback(String clickId) {
        return Observation.createNotStarted(POSTBACK, observationRegistry)
                .contextualName("postback")
                .highCardinalityKeyValue("clickId", clickId)
                .start();
    }

    public void tagResult(Observation observation, ResultatPostback resultat, RaisonRefus raison) {
        observation.lowCardinalityKeyValue(KeyValue.of("resultat", resultat.name().toLowerCase(Locale.ROOT)));
        observation.lowCardinalityKeyValue(KeyValue.of("raison", raison.name()));
    }

    public Observation startCampaignLookup() {
        return Observation.createNotStarted("affiliate.postback.campagne", observationRegistry)
                .contextualName("campaign lookup")
                .start();
    }

    public Observation startBudgetOperation() {
        return Observation.createNotStarted("affiliate.postback.budget", observationRegistry)
                .contextualName("budget reservation")
                .start();
    }
}
