package ma.youcode.affiliatelink.profile.controller;

import ma.youcode.affiliatelink.common.exceptions.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.profile.dto.response.PublisherResponseDTO;
import ma.youcode.affiliatelink.profile.enums.Status;
import ma.youcode.affiliatelink.profile.service.PublisherService;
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

@WebMvcTest(PublisherController.class)
@AutoConfigureMockMvc(addFilters = false)
class PublisherControllerIT {

    private static final String VALID_BODY = """
            {"email":"pub@mail.com","password":"TestPassword123!","firstName":"Sara","lastName":"Alami",
             "niche":"TECH","bio":"My bio","country":"Morocco"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PublisherService publisherService;

    @MockitoBean
    private AdvertiserPostbackRateLimiter rateLimiter;

    @MockitoBean
    private ma.youcode.affiliatelink.common.observability.AffiliateMetrics affiliateMetrics;

    @Test
    void post_returns201_whenBodyIsValid() throws Exception {
        // Given
        when(publisherService.createPublisher(any())).thenReturn(
                PublisherResponseDTO.builder().id(1L).email("pub@mail.com").status(Status.PENDING).build());

        // When / Then
        mockMvc.perform(post("/api/publishers").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void post_returns400_whenFirstNameIsMissing() throws Exception {
        // Given
        String body = """
                {"email":"pub@mail.com","password":"TestPassword123!","lastName":"Alami","niche":"TECH","bio":"My bio","country":"Morocco"}
                """;

        // When / Then
        mockMvc.perform(post("/api/publishers").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void get_returns404_whenPublisherDoesNotExist() throws Exception {
        // Given
        when(publisherService.getPublisherById(99L))
                .thenThrow(new ResourcesNotFoundException("Publisher not found with id: 99"));

        // When / Then
        mockMvc.perform(get("/api/publishers/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Publisher not found with id: 99"));
    }

    @Test
    void post_returns409_whenEmailAlreadyExists() throws Exception {
        // Given
        when(publisherService.createPublisher(any()))
                .thenThrow(new EmailAlreadyExistsException("Email already existe."));

        // When / Then
        mockMvc.perform(post("/api/publishers").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }
}
