
package ma.youcode.affiliatelink.integration;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PublisherControllerTest extends AbstractApiIT {

    @Test
    void createPublisher_shouldReturnCreatedPublisher() throws Exception {

        String body = """
                {
                    "email": "publisher@test.com",
                    "password": "TestPassword123!",
                    "firstName": "John",
                    "lastName": "Doe",
                    "niche": "TECH",
                    "bio": "Technology content creator",
                    "country": "Morocco"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/publishers")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value("publisher@test.com"))
                .andExpect(jsonPath("$.firstName").value("John"))
                .andExpect(jsonPath("$.lastName").value("Doe"))
                .andExpect(jsonPath("$.niche").value("TECH"))
                .andExpect(jsonPath("$.bio").value("Technology content creator"))
                .andExpect(jsonPath("$.country").value("Morocco"))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist())
                .andReturn();

        String location = result.getResponse().getHeader("Location");

        assertNotNull(location);

        assertTrue(location.endsWith(
                "/api/publishers/" + idOf(result)
        ));
    }
}
