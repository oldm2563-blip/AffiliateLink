package ma.youcode.affiliatelink.security;

import ma.youcode.affiliatelink.AbstractMySqlIT;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** B3-04-2: health and info are public, every other Actuator endpoint needs the ADMIN role. */
@SpringBootTest
@AutoConfigureMockMvc
class ActuatorSecurityIT extends AbstractMySqlIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void healthAndProbesArePublic() throws Exception {
        mockMvc.perform(get("/actuator/health")).andExpect(status().isOk());
        mockMvc.perform(get("/actuator/health/liveness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
        mockMvc.perform(get("/actuator/health/readiness"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void infoIsPublicAndDescribesTheApplication() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.app.name").value("affiliatelink"))
                .andExpect(jsonPath("$.app.description").exists())
                .andExpect(jsonPath("$.app.version").exists())
                .andExpect(jsonPath("$.app.contact").exists())
                .andExpect(jsonPath("$.app.developer").exists());
    }

    @Test
    void metricsWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/actuator/metrics")).andExpect(status().isUnauthorized());
    }

    @Test
    void metricsAsPublisherIsForbidden() throws Exception {
        mockMvc.perform(get("/actuator/metrics").with(authentication(user("PUBLISHER"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void metricsAsAdminIsAllowed() throws Exception {
        mockMvc.perform(get("/actuator/metrics").with(authentication(user("ADMIN"))))
                .andExpect(status().isOk());
    }

    private UsernamePasswordAuthenticationToken user(String role) {
        CurrentUser user = new CurrentUser(1L, 1L, role);
        return new UsernamePasswordAuthenticationToken(user, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }
}
