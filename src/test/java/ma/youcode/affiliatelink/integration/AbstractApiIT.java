package ma.youcode.affiliatelink.integration;

import com.jayway.jsonpath.JsonPath;
import ma.youcode.affiliatelink.AbstractMySqlIT;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Base class of the end-to-end tests: real application, real MySQL, no mock.
 * It only holds small helpers that call the REST API.
 */
@SpringBootTest
@AutoConfigureMockMvc
abstract class AbstractApiIT extends AbstractMySqlIT {

    private final Map<Long, String> advertiserTokens = new HashMap<>();
    private final Map<Long, String> offerTokens = new HashMap<>();
    private final Map<Long, String> campaignTokens = new HashMap<>();

    @Autowired
    protected MockMvc mockMvc;
    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    @AfterEach
    void emptyDatabase() {
        cleanDatabase(jdbcTemplate);
    }

    protected long idOf(MvcResult result) throws Exception {
        Number id = JsonPath.read(result.getResponse().getContentAsString(), "$.id");
        return id.longValue();
    }

    protected long registerAdvertiser(String email) throws Exception {
        String body = """
        {
            "email": "%s",
            "password": "TestPassword123!",
            "companyName": "Company %s",
            "sector": "Tech",
            "website": "https://acme.com"
        }
        """.formatted(email, email);
        mockMvc.perform(post("/api/auth/register/advertiser")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return profileIdByEmail(email);
    }

    protected long registerPublisher(String email) throws Exception {
        String body = """
        {
            "email": "%s",
            "password": "TestPassword123!",
            "firstName": "Test",
            "lastName": "Publisher",
            "niche": "TECH",
            "bio": "Test publisher profile",
            "country": "Morocco"
        }
        """.formatted(email);
        mockMvc.perform(post("/api/auth/register/publisher")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        return profileIdByEmail(email);
    }

    protected long profileIdByEmail(String email) {
        return jdbcTemplate.queryForObject("SELECT id FROM profile WHERE email = ?", Long.class, email);
    }

    protected void setProfileStatus(long profileId, String newStatus) throws Exception {
        jdbcTemplate.update("UPDATE profile SET status = ? WHERE id = ?", newStatus, profileId);
    }

    protected long createActiveAdvertiser(String email) throws Exception {
        long id = registerAdvertiser(email);
        setProfileStatus(id, "ACTIVE");
        String loginBody = """
                {"email":"%s","password":"TestPassword123!"}
                """.formatted(email);
        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(loginBody))
                .andExpect(status().isOk()).andReturn();
        advertiserTokens.put(id, JsonPath.read(login.getResponse().getContentAsString(), "$.accessToken"));
        return id;
    }

    protected long createOffre(long advertiserId, String title, String niche, String tagsJson) throws Exception {
        String body = """
                {"title":"%s","description":"Description","landingUrl":"https://shop.com",
                 "niche":"%s","tags":%s}
                """.formatted(title, niche, tagsJson);
        MvcResult result = mockMvc.perform(post("/api/offres?advertiserId=" + advertiserId)
                        .header("Authorization", "Bearer " + advertiserTokens.get(advertiserId))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        long offerId = idOf(result);
        offerTokens.put(offerId, advertiserTokens.get(advertiserId));
        return offerId;
    }

    protected long createCampaign(long offreId, String name) throws Exception {
        String body = """
                {"name":"%s","startDate":"%s","endDate":"%s",
                 "budget":500,"payoutModel":"CPC","payoutValue":0.5}
                """.formatted(name, LocalDate.now(), LocalDate.now().plusDays(30));
        MvcResult result = mockMvc.perform(post("/api/offres/" + offreId + "/campaigns")
                        .header("Authorization", "Bearer " + offerTokens.get(offreId))
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        long campaignId = idOf(result);
        campaignTokens.put(campaignId, offerTokens.get(offreId));
        return campaignId;
    }

    protected void setCampaignStatus(long campaignId, String newStatus) throws Exception {
        mockMvc.perform(patch("/api/campaigns/" + campaignId + "/status")
                        .header("Authorization", "Bearer " + campaignTokens.get(campaignId))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + newStatus + "\"}"))
                .andExpect(status().isNoContent());
    }

    protected String campaignAuthorizationToken(long campaignId) {
        return campaignTokens.get(campaignId);
    }

}
