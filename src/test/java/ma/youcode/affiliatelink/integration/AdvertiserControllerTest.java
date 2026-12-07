
package ma.youcode.affiliatelink.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class AdvertiserControllerTest extends AbstractApiIT {

    private static final String REQUEST_BODY = """
        {
            "email": "advertiser@test.com",
            "password": "TestPassword123!",
            "companyName": "Tech Company",
            "sector": "Technology",
            "website": "https://techcompany.com"
        }
        """;

    @Test
    void createAdvertiser_shouldReturnCreatedAdvertiser() throws Exception {

        MvcResult result = mockMvc.perform(post("/api/advertisers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("advertiser@test.com"))
                .andExpect(jsonPath("$.companyName").value("Tech Company"))
                .andExpect(jsonPath("$.sector").value("Technology"))
                .andExpect(jsonPath("$.website").value("https://techcompany.com"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();

        String location = result.getResponse().getHeader("Location");

        assertNotNull(location);
        assertTrue(location.endsWith("/api/advertisers/" + idOf(result)));
    }

    @Test
    void getAllAdvertisers_shouldReturnAdvertisers() throws Exception {

        mockMvc.perform(post("/api/advertisers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_BODY))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/advertisers")
                        .with(user("testuser")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("advertiser@test.com"))
                .andExpect(jsonPath("$[0].companyName").value("Tech Company"));
    }

    @Test
    void getAdvertiserById_shouldReturnAdvertiser() throws Exception {

        MvcResult creationResult = mockMvc.perform(post("/api/advertisers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_BODY))
                .andExpect(status().isCreated())
                .andReturn();

        long id = idOf(creationResult);

        mockMvc.perform(get("/api/advertisers/{id}", id)
                        .with(user("testuser")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.email").value("advertiser@test.com"))
                .andExpect(jsonPath("$.companyName").value("Tech Company"));
    }
}
