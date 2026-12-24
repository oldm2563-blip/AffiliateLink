package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.common.exceptions.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.profile.dto.response.AdvertiserResponseDTO;
import ma.youcode.affiliatelink.profile.enums.Status;
import ma.youcode.affiliatelink.profile.service.AdvertiserService;
import ma.youcode.affiliatelink.affiliate.service.AdvertiserPostbackRateLimiter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdvertiserController.class)
@AutoConfigureMockMvc(addFilters = false)
class AdvertiserControllerIT {

    private static final String VALID_BODY = """
            {"email":"ads@acme.com","password":"TestPassword123!","companyName":"Acme","sector":"Tech","website":"https://acme.com"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdvertiserService advertiserService;

    @MockitoBean
    private AdvertiserPostbackRateLimiter rateLimiter;

    @MockitoBean
    private ma.youcode.affiliatelink.common.observability.AffiliateMetrics affiliateMetrics;

    @Test
    void post_returns201_whenBodyIsValid() throws Exception {
        // Given
        when(advertiserService.createAdvertiser(any())).thenReturn(
                AdvertiserResponseDTO.builder().id(1L).email("ads@acme.com").status(Status.PENDING).build());

        // When / Then
        mockMvc.perform(post("/api/advertisers").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void post_returns400_whenEmailIsInvalid() throws Exception {
        // Given
        String body = """
                {"email":"not-an-email","password":"TestPassword123!","companyName":"Acme","sector":"Tech","website":"https://acme.com"}
                """;

        // When / Then
        mockMvc.perform(post("/api/advertisers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void get_returns404_whenAdvertiserDoesNotExist() throws Exception {
        // Given
        when(advertiserService.getAdvertiserById(99L))
                .thenThrow(new ResourcesNotFoundException("Advertiser not found with id: 99"));

        // When / Then
        mockMvc.perform(get("/api/advertisers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Advertiser not found with id: 99"));
    }

    @Test
    void post_returns409_whenEmailAlreadyExists() throws Exception {
        // Given
        when(advertiserService.createAdvertiser(any()))
                .thenThrow(new EmailAlreadyExistsException("Email already existe."));

        // When / Then
        mockMvc.perform(post("/api/advertisers").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message").value("Email already existe."));
    }
}
