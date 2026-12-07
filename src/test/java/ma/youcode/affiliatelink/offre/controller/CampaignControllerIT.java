package ma.youcode.affiliatelink.offre.controller;

import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.offre.dto.CampaignResponseDTO;
import ma.youcode.affiliatelink.offre.enums.CampaignStatus;
import ma.youcode.affiliatelink.offre.service.CampaignService;
import ma.youcode.affiliatelink.offre.service.OffreService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Covers the campaign endpoints: PATCH /api/campaigns/{id}/status (CampaignController)
 * and POST /api/offres/{id}/campaigns (OffreController).
 */
@WebMvcTest({CampaignController.class, OffreController.class})
class CampaignControllerIT {

    private static final String VALID_CAMPAIGN = """
            {"name":"Summer","startDate":"2030-01-01","endDate":"2030-02-01",
             "budget":500,"payoutModel":"CPC","payoutValue":0.5}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CampaignService campaignService;

    @MockitoBean
    private OffreService offreService;

    @Test
    void postCampaign_returns201_whenBodyIsValid() throws Exception {
        // Given
        when(campaignService.createCampaign(any(), any())).thenReturn(
                CampaignResponseDTO.builder().id(1L).name("Summer").status(CampaignStatus.DRAFT).build());

        // When / Then
        mockMvc.perform(post("/api/offres/1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_CAMPAIGN))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void postCampaign_returns400_whenPayoutValueIsZero() throws Exception {
        // Given
        String body = VALID_CAMPAIGN.replace("0.5", "0");

        // When / Then
        mockMvc.perform(post("/api/offres/1/campaigns").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postCampaign_returns404_whenOfferDoesNotExist() throws Exception {
        // Given
        when(campaignService.createCampaign(any(), any()))
                .thenThrow(new ResourcesNotFoundException("Offer not found with id: 1"));

        // When / Then
        mockMvc.perform(post("/api/offres/1/campaigns")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_CAMPAIGN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void patchStatus_returns204_whenTransitionIsAllowed() throws Exception {
        // When / Then
        mockMvc.perform(patch("/api/campaigns/1/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void patchStatus_returns400_whenStatusIsMissing() throws Exception {
        // When / Then
        mockMvc.perform(patch("/api/campaigns/1/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchStatus_returns404_whenCampaignDoesNotExist() throws Exception {
        // Given
        doThrow(new ResourcesNotFoundException("Campaign not found with id: 99"))
                .when(campaignService).updateCampaignStatus(99L, CampaignStatus.ACTIVE);

        // When / Then
        mockMvc.perform(patch("/api/campaigns/99/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Campaign not found with id: 99"));
    }

    @Test
    void patchStatus_returns409_whenTransitionIsForbidden() throws Exception {
        // Given
        doThrow(new BusinessRuleException("Only ACTIVE campaigns can be paused."))
                .when(campaignService).updateCampaignStatus(1L, CampaignStatus.PAUSED);

        // When / Then
        mockMvc.perform(patch("/api/campaigns/1/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PAUSED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Only ACTIVE campaigns can be paused."));
    }
}
