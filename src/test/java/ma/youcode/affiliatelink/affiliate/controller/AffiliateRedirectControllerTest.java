package ma.youcode.affiliatelink.affiliate.controller;

import ma.youcode.affiliatelink.affiliate.dto.AffiliateRedirectResult;
import ma.youcode.affiliatelink.affiliate.service.AffiliateRedirectService;
import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AffiliateRedirectControllerTest {

    @Test
    void redirectsToTheCampaignWithTheClickId() throws Exception {
        AffiliateRedirectService service = mock(AffiliateRedirectService.class);
        when(service.recordClickAndGetDestination("code", "127.0.0.1"))
                .thenReturn(new AffiliateRedirectResult("https://brand.example/deal?src=link", "click-123", true));
        MockMvc mockMvc = standaloneSetup(new AffiliateRedirectController(service)).build();

        mockMvc.perform(get("/r/code"))
                .andExpect(status().isFound())
                .andExpect(header().string("Location",
                        "https://brand.example/deal?src=link&aff_click_id=click-123"));
    }
}
