
package ma.youcode.affiliatelink.offre.controller;

import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.offre.dto.CampaignResponseDTO;
import ma.youcode.affiliatelink.offre.dto.CreateCampaignRequestDTO;
import ma.youcode.affiliatelink.offre.enums.CampaignStatus;
import ma.youcode.affiliatelink.offre.service.CampaignService;
import ma.youcode.affiliatelink.offre.service.OffreService;
import ma.youcode.affiliatelink.affiliate.service.AdvertiserPostbackRateLimiter;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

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

    @MockitoBean
    private AdvertiserPostbackRateLimiter rateLimiter;

    @MockitoBean
    private ma.youcode.affiliatelink.common.observability.AffiliateMetrics affiliateMetrics;

    private CurrentUser advertiserUser() {
        return new CurrentUser(100L, 1L, "ADVERTISER");
    }

    private UsernamePasswordAuthenticationToken advertiserAuthentication() {
        CurrentUser user = advertiserUser();

        return new UsernamePasswordAuthenticationToken(
                user,
                null,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority(
                        "ROLE_" + user.role()))
        );
    }

    @Test
    void postCampaign_returns201_whenBodyIsValid() throws Exception {
        when(campaignService.createCampaign(
                eq(1L),
                any(CreateCampaignRequestDTO.class),
                any(CurrentUser.class)
        )).thenReturn(
                CampaignResponseDTO.builder()
                        .id(1L)
                        .name("Summer")
                        .status(CampaignStatus.DRAFT)
                        .build()
        );

        mockMvc.perform(post("/api/offres/1/campaigns")
                        .with(authentication(advertiserAuthentication()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CAMPAIGN))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void postCampaign_returns400_whenPayoutValueIsZero() throws Exception {
        String body = VALID_CAMPAIGN.replace("0.5", "0");

        mockMvc.perform(post("/api/offres/1/campaigns")
                        .with(authentication(advertiserAuthentication()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void postCampaign_returns404_whenOfferDoesNotExist() throws Exception {
        when(campaignService.createCampaign(
                eq(1L),
                any(CreateCampaignRequestDTO.class),
                any(CurrentUser.class)
        )).thenThrow(new ResourcesNotFoundException("Offer not found with id: 1"));

        mockMvc.perform(post("/api/offres/1/campaigns")
                        .with(authentication(advertiserAuthentication()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_CAMPAIGN))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void patchStatus_returns204_whenTransitionIsAllowed() throws Exception {
        mockMvc.perform(patch("/api/campaigns/1/status")
                        .with(authentication(advertiserAuthentication()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void patchStatus_returns400_whenStatusIsMissing() throws Exception {
        mockMvc.perform(patch("/api/campaigns/1/status")
                        .with(authentication(advertiserAuthentication()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patchStatus_returns404_whenCampaignDoesNotExist() throws Exception {
        doThrow(new ResourcesNotFoundException("Campaign not found with id: 99"))
                .when(campaignService)
                .updateCampaignStatus(
                        eq(99L),
                        eq(CampaignStatus.ACTIVE),
                        any(CurrentUser.class)
                );

        mockMvc.perform(patch("/api/campaigns/99/status")
                        .with(authentication(advertiserAuthentication()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message")
                        .value("Campaign not found with id: 99"));
    }

    @Test
    void patchStatus_returns409_whenTransitionIsForbidden() throws Exception {
        doThrow(new BusinessRuleException("Only ACTIVE campaigns can be paused."))
                .when(campaignService)
                .updateCampaignStatus(
                        eq(1L),
                        eq(CampaignStatus.PAUSED),
                        any(CurrentUser.class)
                );

        mockMvc.perform(patch("/api/campaigns/1/status")
                        .with(authentication(advertiserAuthentication()))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"PAUSED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message")
                        .value("Only ACTIVE campaigns can be paused."));
    }
}
