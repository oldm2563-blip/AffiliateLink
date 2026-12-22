package ma.youcode.affiliatelink.common.web;

import ma.youcode.affiliatelink.AbstractMySqlIT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Invalid input from a caller without a token must give 400 with details, not an empty 401. */
@SpringBootTest
@AutoConfigureMockMvc
class AnonymousValidationIT extends AbstractMySqlIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void registerWithInvalidEmailReturns400WithFieldDetails() throws Exception {
        mockMvc.perform(post("/api/auth/register/advertiser")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"not-an-email","password":"TestPassword123!",
                                 "companyName":"Acme","sector":"Tech","website":"https://acme.com"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details", hasItem(startsWith("email"))));
    }

    @Test
    void unknownEnumInQueryReturns400() throws Exception {
        mockMvc.perform(get("/api/offres").param("niche", "NOPE"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{not json"))
                .andExpect(status().isBadRequest());
    }
}