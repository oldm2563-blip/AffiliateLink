package ma.youcode.affiliatelink.common.observability;

import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.Timer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics.CausePause;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics.DecisionCommission;
import ma.youcode.affiliatelink.common.observability.AffiliateMetrics.ResultatPostback;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** One test per business metric: name, tags and value (B3-05-4). */
class AffiliateMetricsTest {

    /** Every tag key allowed on affiliate.* metrics. None of them is an identifier. */
    private static final Set<String> ALLOWED_TAG_KEYS =
            Set.of("facturable", "resultat", "raison", "modele", "decision", "cause");

    private SimpleMeterRegistry registry;
    private AffiliateMetrics metrics;

    @BeforeEach
    void setUp() {
        registry = new SimpleMeterRegistry();
        metrics = new AffiliateMetrics(registry);
    }

    @Test
    void clicsAreCountedByFacturable() {
        metrics.clic(true);
        metrics.clic(true);
        metrics.clic(false);

        assertThat(registry.get("affiliate.clics").tag("facturable", "true").counter().count()).isEqualTo(2.0);
        assertThat(registry.get("affiliate.clics").tag("facturable", "false").counter().count()).isEqualTo(1.0);
    }

    @Test
    void postbacksAreTimedByResultatAndRaison() {
        metrics.postback(metrics.demarrerPostback(), ResultatPostback.ACCEPTE, RaisonRefus.AUCUNE);
        metrics.postback(metrics.demarrerPostback(), ResultatPostback.DOUBLON, RaisonRefus.AUCUNE);
        metrics.postback(metrics.demarrerPostback(), ResultatPostback.REFUSE, RaisonRefus.FENETRE_DEPASSEE);
        metrics.postback(metrics.demarrerPostback(), ResultatPostback.REFUSE, RaisonRefus.FENETRE_DEPASSEE);

        Timer accepted = registry.get("affiliate.postbacks")
                .tags("resultat", "accepte", "raison", "AUCUNE").timer();
        Timer duplicate = registry.get("affiliate.postbacks")
                .tags("resultat", "doublon", "raison", "AUCUNE").timer();
        Timer refused = registry.get("affiliate.postbacks")
                .tags("resultat", "refuse", "raison", "FENETRE_DEPASSEE").timer();
        assertThat(accepted.count()).isEqualTo(1);
        assertThat(duplicate.count()).isEqualTo(1);
        assertThat(refused.count()).isEqualTo(2);
        assertThat(refused.totalTime(TimeUnit.NANOSECONDS)).isGreaterThanOrEqualTo(0.0);
    }

    @Test
    void rateLimitedPostbacksHaveNoTag() {
        metrics.postbackLimite();
        metrics.postbackLimite();

        var counter = registry.get("affiliate.postbacks.limites").counter();
        assertThat(counter.count()).isEqualTo(2.0);
        assertThat(counter.getId().getTags()).isEmpty();
    }

    @Test
    void commissionsAreCountedByModele() {
        metrics.commission("CPC");
        metrics.commission("CPL");
        metrics.commission("CPA_FIXED");
        metrics.commission("CPA_PERCENT");

        assertThat(registry.get("affiliate.commissions").tag("modele", "CPC").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("affiliate.commissions").tag("modele", "CPL").counter().count()).isEqualTo(1.0);
        assertThat(registry.get("affiliate.commissions").tag("modele", "CPA").counter().count()).isEqualTo(2.0);
    }

    @Test
    void commissionDecisionsAreCountedByDecision() {
        metrics.decision(DecisionCommission.VALIDEE);
        metrics.decision(DecisionCommission.REFUSEE);
        metrics.decision(DecisionCommission.REFUSEE);

        assertThat(registry.get("affiliate.commissions.decisions").tag("decision", "validee").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.get("affiliate.commissions.decisions").tag("decision", "refusee").counter().count())
                .isEqualTo(2.0);
    }

    @Test
    void campaignPausesAreCountedByCause() {
        metrics.pauses(CausePause.BUDGET_EPUISE, 1);
        metrics.pauses(CausePause.ADVERTISER_SUSPENDU, 3);
        metrics.pauses(CausePause.ADVERTISER_SUSPENDU, 0);

        assertThat(registry.get("affiliate.campagnes.pauses").tag("cause", "budget_epuise").counter().count())
                .isEqualTo(1.0);
        assertThat(registry.get("affiliate.campagnes.pauses").tag("cause", "advertiser_suspendu").counter().count())
                .isEqualTo(3.0);
    }

    @Test
    void noIdentifierIsEverUsedAsATag() {
        metrics.clic(true);
        metrics.postback(metrics.demarrerPostback(), ResultatPostback.REFUSE, RaisonRefus.CLIC_INCONNU);
        metrics.postbackLimite();
        metrics.commission("CPC");
        metrics.decision(DecisionCommission.VALIDEE);
        metrics.pauses(CausePause.BUDGET_EPUISE, 1);

        assertThat(registry.getMeters()).hasSize(6);
        for (Meter meter : registry.getMeters()) {
            assertThat(meter.getId().getName()).startsWith("affiliate.");
            for (Tag tag : meter.getId().getTags()) {
                assertThat(ALLOWED_TAG_KEYS).as("tag key on %s", meter.getId().getName()).contains(tag.getKey());
                assertThat(tag.getValue()).doesNotContainPattern("\\d");
            }
        }
    }
}
