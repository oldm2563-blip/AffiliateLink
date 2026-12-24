package ma.youcode.affiliatelink.offre.controller;

import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.offre.dto.OffreResponseDTO;
import ma.youcode.affiliatelink.offre.service.CampaignService;
import ma.youcode.affiliatelink.offre.service.OffreService;
import ma.youcode.affiliatelink.affiliate.service.AdvertiserPostbackRateLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(OffreController.class)
class OffreControllerIT {

    private static final String VALID_OFFRE = """
            {"title":"Phone","description":"A phone","landingUrl":"https://shop.com","niche":"TECH","tags":["java"]}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OffreService offreService;

    @MockitoBean
    private CampaignService campaignService;

    @MockitoBean
    private AdvertiserPostbackRateLimiter rateLimiter;

    @MockitoBean
    private ma.youcode.affiliatelink.common.observability.AffiliateMetrics affiliateMetrics;

    @Test
    void post_returns201_whenBodyIsValid() throws Exception {
        // Given
        when(offreService.createOffre(any(), any())).thenReturn(
                OffreResponseDTO.builder().id(1L).title("Phone").build());

        // When / Then
        mockMvc.perform(post("/api/offres?advertiserId=1")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_OFFRE))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Phone"));
    }

    @Test
    void post_returns400_whenTitleIsBlank() throws Exception {
        // Given
        String body = """
                {"title":"","description":"A phone","landingUrl":"https://shop.com","niche":"TECH"}
                """;

        // When / Then
        mockMvc.perform(post("/api/offres?advertiserId=1").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void post_returns404_whenAdvertiserDoesNotExist() throws Exception {
        // Given
        when(offreService.createOffre(any(), any()))
                .thenThrow(new ResourcesNotFoundException("Advertiser not found with id: 1"));

        // When / Then
        mockMvc.perform(post("/api/offres?advertiserId=1")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_OFFRE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void post_returns409_whenAdvertiserIsNotActive() throws Exception {
        // Given
        when(offreService.createOffre(any(), any()))
                .thenThrow(new BusinessRuleException("Advertiser is not active"));

        // When / Then
        mockMvc.perform(post("/api/offres?advertiserId=1")
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_OFFRE))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Advertiser is not active"));
    }

    @Test
    void get_returns404_whenOfferDoesNotExist() throws Exception {
        // Given
        when(offreService.getOffreById(99L))
                .thenThrow(new ResourcesNotFoundException("Offer not found with id: 99"));

        // When / Then
        mockMvc.perform(get("/api/offres/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Offer not found with id: 99"));
    }
}
