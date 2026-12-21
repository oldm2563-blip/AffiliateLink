package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.profile.dto.response.ProfileStatusResponseDTO;
import ma.youcode.affiliatelink.profile.enums.Status;
import ma.youcode.affiliatelink.profile.service.ProfileService;
import ma.youcode.affiliatelink.affiliate.service.AdvertiserPostbackRateLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminProfileController.class)
class AdminProfileControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProfileService profileService;

    @MockitoBean
    private AdvertiserPostbackRateLimiter rateLimiter;

    @MockitoBean
    private ma.youcode.affiliatelink.common.observability.AffiliateMetrics affiliateMetrics;

    // No 201 / 409 on this controller: it only updates a status (200 on success).

    @Test
    void patch_returns200_whenBodyIsValid() throws Exception {
        // Given
        when(profileService.updateStatus(eq(1L), any())).thenReturn(
                ProfileStatusResponseDTO.builder().id(1L).status(Status.ACTIVE).build());

        // When / Then
        mockMvc.perform(patch("/api/admin/profiles/1/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void patch_returns400_whenStatusIsMissing() throws Exception {
        // When / Then
        mockMvc.perform(patch("/api/admin/profiles/1/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void patch_returns404_whenProfileDoesNotExist() throws Exception {
        // Given
        when(profileService.updateStatus(eq(99L), any()))
                .thenThrow(new ResourcesNotFoundException("Profile not found with id: 99"));

        // When / Then
        mockMvc.perform(patch("/api/admin/profiles/99/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ACTIVE\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Profile not found with id: 99"));
    }
}
