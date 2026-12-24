package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.AbstractMySqlIT;
import ma.youcode.affiliatelink.affiliate.dto.AffiliateRedirectResult;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/** Simultaneous clicks against a real MySQL: budgets and billable clicks must stay exact. */
@SpringBootTest
class ConcurrentClickIT extends AbstractMySqlIT {

    private static final int THREADS = 8;

    @Autowired
    private AffiliateRedirectService redirectService;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void emptyDatabase() {
        jdbcTemplate.update("DELETE FROM affiliate_commissions");
        jdbcTemplate.update("DELETE FROM affiliate_conversions");
        jdbcTemplate.update("DELETE FROM affiliate_clicks");
        jdbcTemplate.update("DELETE FROM participations");
        cleanDatabase(jdbcTemplate);
    }

    @Test
    void simultaneousClicksNeverLoseABudgetReservation() throws Exception {
        long campaignId = createCpcCampaign("1000.00", "4.00");
        for (int i = 0; i < THREADS; i++) createParticipation(campaignId, i + 1, "link-" + i);

        runTogether(i -> redirectService.recordClickAndGetDestination("link-" + i, "203.0.113." + i));

        BigDecimal commissions = jdbcTemplate.queryForObject(
                "SELECT SUM(amount) FROM affiliate_commissions", BigDecimal.class);
        assertThat(commissions).isEqualByComparingTo("32.00");
        assertThat(reservedBudget(campaignId)).isEqualByComparingTo(commissions);
    }

    @Test
    void simultaneousClicksFromOneVisitorAreBilledOnce() throws Exception {
        long campaignId = createCpcCampaign("1000.00", "4.00");
        createParticipation(campaignId, 1, "link");

        runTogether(i -> redirectService.recordClickAndGetDestination("link", "203.0.113.7"));

        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM affiliate_clicks", Integer.class)).isEqualTo(THREADS);
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM affiliate_clicks WHERE billable = TRUE", Integer.class)).isEqualTo(1);
        assertThat(reservedBudget(campaignId)).isEqualByComparingTo("4.00");
    }

    @Test
    void visitorIsStillRedirectedWhenTheBudgetCannotPayTheClick() {
        long campaignId = createCpcCampaign("3.00", "4.00");
        createParticipation(campaignId, 1, "link");

        AffiliateRedirectResult result = redirectService.recordClickAndGetDestination("link", "203.0.113.7");

        assertThat(result.landingUrl()).isEqualTo("https://shop.example");
        assertThat(result.billable()).isFalse();
        assertThat(result.commissionId()).isNull();
        assertThat(jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM affiliate_clicks WHERE billable = FALSE", Integer.class)).isEqualTo(1);
        assertThat(reservedBudget(campaignId)).isEqualByComparingTo("0.00");
    }

    private interface Click {
        AffiliateRedirectResult run(int index);
    }

    private void runTogether(Click click) throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(THREADS);
        try {
            CountDownLatch start = new CountDownLatch(1);
            List<Future<AffiliateRedirectResult>> futures = new ArrayList<>();
            for (int i = 0; i < THREADS; i++) {
                int index = i;
                Callable<AffiliateRedirectResult> task = () -> {
                    start.await();
                    return click.run(index);
                };
                futures.add(pool.submit(task));
            }
            start.countDown();
            for (Future<AffiliateRedirectResult> future : futures) future.get(30, TimeUnit.SECONDS);
        } finally {
            pool.shutdownNow();
        }
    }

    private long createCpcCampaign(String budget, String payout) {
        jdbcTemplate.update("INSERT INTO offres (advertiser_id, title, description, landing_url, niche, created_at) "
                + "VALUES (42, 'Offer', 'Description', 'https://shop.example', 'TECH', NOW(6))");
        Long offreId = jdbcTemplate.queryForObject("SELECT MAX(id) FROM offres", Long.class);
        jdbcTemplate.update("INSERT INTO campaigns (name, start_date, end_date, budget, payout_model, payout_value, "
                        + "status, offre_id) VALUES ('Campaign', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), "
                        + "?, 'CPC', ?, 'ACTIVE', ?)",
                new BigDecimal(budget), new BigDecimal(payout), offreId);
        return jdbcTemplate.queryForObject("SELECT MAX(id) FROM campaigns", Long.class);
    }

    private void createParticipation(long campaignId, long publisherId, String code) {
        jdbcTemplate.update("INSERT INTO participations (publisher_id, campaign_id, affiliate_code, created_at) "
                + "VALUES (?, ?, ?, NOW(6))", publisherId, campaignId, code);
    }

    private BigDecimal reservedBudget(long campaignId) {
        return jdbcTemplate.queryForObject(
                "SELECT reserved_budget FROM campaigns WHERE id = ?", BigDecimal.class, campaignId);
    }
}
