package ma.youcode.affiliatelink.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AdvertiserRegistrationIT extends AbstractApiIT {

    @Test
    void registerAdvertiser_thenGetProfile() throws Exception {
        // Given / When
        long id = registerAdvertiser("ads@acme.com");

        // Then
        mockMvc.perform(get("/api/advertisers/" + id).with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("ads@acme.com"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void registerTwiceWithTheSameEmail_returns409_andCreatesOnlyOneProfile() throws Exception {
        // Given
        registerAdvertiser("ads@acme.com");
        String secondBody = """
                {"email":"ads@acme.com","password":"TestPassword123!","companyName":"Another company","sector":"Tech","website":"https://acme.com"}
                """;

        // When / Then
        mockMvc.perform(post("/api/auth/register/advertiser").contentType(MediaType.APPLICATION_JSON).content(secondBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        mockMvc.perform(get("/api/advertisers").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void getUnknownAdvertiser_returns404() throws Exception {
        mockMvc.perform(get("/api/advertisers/999999").with(user("admin").roles("ADMIN")))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
