package ma.youcode.affiliatelink.integration;

import org.junit.jupiter.api.Test;

import java.time.Duration;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdvertiserSuspensionIT extends AbstractApiIT {

    @Test
    void suspendingAnAdvertiser_pausesItsActiveCampaigns() throws Exception {
        // Given: an active advertiser with one ACTIVE campaign
        long advertiserId = createActiveAdvertiser("ads@acme.com");
        long offreId = createOffre(advertiserId, "Phone", "TECH", "[]");
        long campaignId = createCampaign(offreId, "Summer");
        setCampaignStatus(campaignId, "ACTIVE");

        // When
        setProfileStatus(advertiserId, "SUSPENDED");

        // Then: the pause is done asynchronously, after the commit
        await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                mockMvc.perform(get("/api/offres/" + offreId))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.campaigns[0].status").value("PAUSED")));
    }
}
