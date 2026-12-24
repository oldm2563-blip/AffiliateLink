package ma.youcode.affiliatelink.affiliate.controller;

import ma.youcode.affiliatelink.AbstractMySqlIT;
import ma.youcode.affiliatelink.affiliate.dto.PostbackRequest;
import ma.youcode.affiliatelink.affiliate.dto.PostbackResponse;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;
import ma.youcode.affiliatelink.affiliate.service.PostbackService;
import ma.youcode.affiliatelink.security.CurrentUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class PostbackControllerIT extends AbstractMySqlIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PostbackService postbackService;

    @Test
    void advertiserCanSubmitAPostbackAndReceivesCreated() throws Exception {
        PostbackRequest request = new PostbackRequest(
                "8c3960fe-470e-4bfa-b17b-716d887bdc85", "CMD-1001", ConversionType.SALE);
        when(postbackService.declare(41L, request)).thenReturn(new PostbackResponse(73L, true));

        mockMvc.perform(post("/api/affiliate/postbacks")
                        .with(authentication(userAuthentication("ADVERTISER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clickId":"8c3960fe-470e-4bfa-b17b-716d887bdc85",
                                 "orderNumber":"CMD-1001","conversionType":"SALE"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.conversionId").value(73))
                .andExpect(jsonPath("$.created").value(true));

        verify(postbackService).declare(41L, request);
    }

    @Test
    void publisherCannotSubmitAPostback() throws Exception {
        mockMvc.perform(post("/api/affiliate/postbacks")
                        .with(authentication(userAuthentication("PUBLISHER")))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clickId":"8c3960fe-470e-4bfa-b17b-716d887bdc85",
                                 "orderNumber":"CMD-1001","conversionType":"SALE"}
                                """))
                .andExpect(status().isForbidden());
    }

    private UsernamePasswordAuthenticationToken userAuthentication(String role) {
        CurrentUser user = new CurrentUser(201L, 41L, role);
        return new UsernamePasswordAuthenticationToken(user, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }
}
