package ma.youcode.affiliatelink.integration;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class OffreSearchIT extends AbstractApiIT {

    // Given (for every test): 3 offers of one active advertiser
    @BeforeEach
    void createThreeOffers() throws Exception {
        long advertiserId = createActiveAdvertiser("ads@acme.com");
        createOffre(advertiserId, "Gaming Phone", "TECH", "[\"Java\"]");
        createOffre(advertiserId, "Laptop", "TECH", "[]");
        createOffre(advertiserId, "Pizza Deal", "FOOD", "[]");
    }

    @Test
    void search_byNiche() throws Exception {
        mockMvc.perform(get("/api/offres?niche=FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Pizza Deal"));
    }

    @Test
    void search_byTag_findsTheLowercaseTag() throws Exception {
        mockMvc.perform(get("/api/offres?tag=java"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Gaming Phone"));
    }

    @Test
    void search_withoutCriteria_returnsEverything() throws Exception {
        mockMvc.perform(get("/api/offres"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3));
    }

    @Test
    void search_isPaginated() throws Exception {
        mockMvc.perform(get("/api/offres?page=1&size=2&sort=title,asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].title").value("Pizza Deal"));
    }

    @Test
    void search_isSorted() throws Exception {
        mockMvc.perform(get("/api/offres?sort=title,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Pizza Deal"))
                .andExpect(jsonPath("$.content[2].title").value("Gaming Phone"));
    }
}
