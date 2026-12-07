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
        MvcResult result = mockMvc.perform(post("/api/advertisers")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return idOf(result);
    }

    protected void setProfileStatus(long profileId, String newStatus) throws Exception {
        mockMvc.perform(patch("/api/admin/profiles/" + profileId + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + newStatus + "\"}"))
                .andExpect(status().isOk());
    }

    protected long createActiveAdvertiser(String email) throws Exception {
        long id = registerAdvertiser(email);
        setProfileStatus(id, "ACTIVE");
        return id;
    }

    protected long createOffre(long advertiserId, String title, String niche, String tagsJson) throws Exception {
        String body = """
                {"title":"%s","description":"Description","landingUrl":"https://shop.com",
                 "niche":"%s","tags":%s}
                """.formatted(title, niche, tagsJson);
        MvcResult result = mockMvc.perform(post("/api/offres?advertiserId=" + advertiserId)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return idOf(result);
    }

    protected long createCampaign(long offreId, String name) throws Exception {
        String body = """
                {"name":"%s","startDate":"%s","endDate":"%s",
                 "budget":500,"payoutModel":"CPC","payoutValue":0.5}
                """.formatted(name, LocalDate.now(), LocalDate.now().plusDays(30));
        MvcResult result = mockMvc.perform(post("/api/offres/" + offreId + "/campaigns")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return idOf(result);
    }

    protected void setCampaignStatus(long campaignId, String newStatus) throws Exception {
        mockMvc.perform(patch("/api/campaigns/" + campaignId + "/status")
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"" + newStatus + "\"}"))
                .andExpect(status().isNoContent());
    }

}
