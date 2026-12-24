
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
    void registerAdvertiser_shouldCreateProfileAndAccount() throws Exception {
        mockMvc.perform(post("/api/auth/register/advertiser")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(REQUEST_BODY))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/advertisers/{id}", profileIdByEmail("advertiser@test.com"))
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("advertiser@test.com"))
                .andExpect(jsonPath("$.companyName").value("Tech Company"))
                .andExpect(jsonPath("$.sector").value("Technology"))
                .andExpect(jsonPath("$.website").value("https://techcompany.com"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void getAllAdvertisers_shouldReturnAdvertisers() throws Exception {

        registerAdvertiser("advertiser@test.com");

        mockMvc.perform(get("/api/advertisers")
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("advertiser@test.com"))
                .andExpect(jsonPath("$[0].companyName").value("Company advertiser@test.com"));
    }

    @Test
    void getAdvertiserById_shouldReturnAdvertiser() throws Exception {

        registerAdvertiser("advertiser@test.com");
        long id = profileIdByEmail("advertiser@test.com");

        mockMvc.perform(get("/api/advertisers/{id}", id)
                        .with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.email").value("advertiser@test.com"))
                .andExpect(jsonPath("$.companyName").value("Company advertiser@test.com"));
    }

    @Test
    void advertiser_canReadOnlyTheirOwnProfile() throws Exception {
        createActiveAdvertiser("owner@test.com");
        long otherId = registerAdvertiser("other@test.com");
        String login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"owner@test.com","password":"TestPassword123!"}
                                """))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String token = "Bearer " + com.jayway.jsonpath.JsonPath.<String>read(login, "$.accessToken");

        mockMvc.perform(get("/api/advertisers/me").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("owner@test.com"));
        mockMvc.perform(get("/api/advertisers/{id}", otherId).header("Authorization", token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/advertisers").header("Authorization", token))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/advertisers/{id}", otherId))
                .andExpect(status().isUnauthorized());
    }
}
