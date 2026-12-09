
package ma.youcode.affiliatelink.affiliate.controller;

import ma.youcode.affiliatelink.affiliate.entity.Participation;
import ma.youcode.affiliatelink.affiliate.service.ParticipationService;
import ma.youcode.affiliatelink.AbstractMySqlIT;
import ma.youcode.affiliatelink.security.CurrentUser;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

@SpringBootTest
@AutoConfigureMockMvc
class ParticipationControllerIT extends AbstractMySqlIT {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ParticipationService participationService;

    private CurrentUser publisherUser() {
        return new CurrentUser(100L, 10L, "PUBLISHER");
    }

    private CurrentUser advertiserUser() {
        return new CurrentUser(101L, 1L, "ADVERTISER");
    }

    private UsernamePasswordAuthenticationToken userAuthentication(
            CurrentUser user
    ) {
        return new UsernamePasswordAuthenticationToken(
                user,
                null,
                java.util.List.of(new org.springframework.security.core.authority.SimpleGrantedAuthority(
                        "ROLE_" + user.role()))
        );
    }

    @Test
    void postParticipation_returns201_whenPublisherJoins() throws Exception {
        Participation participation = new Participation();
        participation.setId(1L);
        participation.setPublisherId(10L);
        participation.setCampaignId(20L);
        participation.setAffiliateCode("test-affiliate-code");

        when(participationService.joinCampaign(
                eq(20L),
                any(CurrentUser.class)
        )).thenReturn(participation);

        mockMvc.perform(post("/api/affiliate/participations/20")
                        .with(authentication(userAuthentication(publisherUser()))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.publisherId").value(10))
                .andExpect(jsonPath("$.campaignId").value(20))
                .andExpect(jsonPath("$.affiliateCode").value("test-affiliate-code"));
    }

    @Test
    void postParticipation_returns403_whenUserIsNotPublisher() throws Exception {
        mockMvc.perform(post("/api/affiliate/participations/20")
                        .with(authentication(userAuthentication(advertiserUser()))))
                .andExpect(status().isForbidden());

        verifyNoInteractions(participationService);
    }

    @Test
    void postParticipation_returns409_whenParticipationAlreadyExists() throws Exception {
        when(participationService.joinCampaign(
                eq(20L),
                any(CurrentUser.class)
        )).thenThrow(new BusinessRuleException(
                "You are already participating in this campaign"
        ));

        mockMvc.perform(post("/api/affiliate/participations/20")
                        .with(authentication(userAuthentication(publisherUser()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void postParticipation_returns409_whenCampaignIsInactive() throws Exception {
        when(participationService.joinCampaign(
                eq(20L),
                any(CurrentUser.class)
        )).thenThrow(new BusinessRuleException("Campaign is not active"));

        mockMvc.perform(post("/api/affiliate/participations/20")
                        .with(authentication(userAuthentication(publisherUser()))))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Campaign is not active"));
    }

    @Test
    void postParticipation_returns404_whenCampaignDoesNotExist() throws Exception {
        when(participationService.joinCampaign(
                eq(99L),
                any(CurrentUser.class)
        )).thenThrow(new ResourcesNotFoundException("Campaign not found"));

        mockMvc.perform(post("/api/affiliate/participations/99")
                        .with(authentication(userAuthentication(publisherUser()))))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
