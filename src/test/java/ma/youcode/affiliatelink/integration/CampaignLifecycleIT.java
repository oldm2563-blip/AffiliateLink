package ma.youcode.affiliatelink.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class CampaignLifecycleIT extends AbstractApiIT {

    @Test
    void activatingASecondCampaign_pausesTheFirstOne() throws Exception {
        // Given: an active advertiser, one offer and two DRAFT campaigns
        long advertiserId = createActiveAdvertiser("ads@acme.com");
        long offreId = createOffre(advertiserId, "Phone", "TECH", "[]");
        long first = createCampaign(offreId, "First");
        long second = createCampaign(offreId, "Second");

        // When: the first one is activated, then the second one
        setCampaignStatus(first, "ACTIVE");
        setCampaignStatus(second, "ACTIVE");

        // Then
        mockMvc.perform(get("/api/offres/" + offreId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.campaigns[?(@.id == " + first + ")].status").value("PAUSED"))
                .andExpect(jsonPath("$.campaigns[?(@.id == " + second + ")].status").value("ACTIVE"));
    }

    @Test
    void pausingADraftCampaign_returns409() throws Exception {
        // Given
        long advertiserId = createActiveAdvertiser("ads@acme.com");
        long offreId = createOffre(advertiserId, "Phone", "TECH", "[]");
        long campaignId = createCampaign(offreId, "First");

        // When / Then
        mockMvc.perform(patch("/api/campaigns/" + campaignId + "/status")
                        .header("Authorization", "Bearer " + campaignAuthorizationToken(campaignId))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAUSED\"}"))
                .andExpect(status().isConflict());
    }
}
