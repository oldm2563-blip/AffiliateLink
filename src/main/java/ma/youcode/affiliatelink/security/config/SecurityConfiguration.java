package ma.youcode.affiliatelink.security.config;

import ma.youcode.affiliatelink.security.CurrentUser;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.web.SecurityFilterChain;

import java.util.List;

import static org.springframework.security.config.http.SessionCreationPolicy.STATELESS;

@Configuration
@EnableMethodSecurity
public class SecurityConfiguration {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
                .sessionManagement(session -> session.sessionCreationPolicy(STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Actuator: health (with liveness/readiness) and info are public, the rest is ADMIN only.
                        .requestMatchers(EndpointRequest.to("health", "info")).permitAll()
                        .requestMatchers(EndpointRequest.toAnyEndpoint()).hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST,
                                "/api/auth/register/advertiser",
                                "/api/auth/register/publisher",
                                "/api/auth/login",
                                "/api/auth/refresh",
                                "/api/auth/logout").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/publishers", "/api/advertisers").denyAll()
                        .requestMatchers(HttpMethod.GET,
                                "/api/offres", "/api/offres/**", "/api/campaigns",
                                "/r/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/offres").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.POST, "/api/offres/*/campaigns").hasAnyRole("ADVERTISER", "ADMIN")
                        .requestMatchers(HttpMethod.PUT, "/api/offres/**").hasAnyRole("ADVERTISER", "ADMIN")
                        .requestMatchers(HttpMethod.PATCH, "/api/campaigns/*/status").hasAnyRole("ADVERTISER", "ADMIN")
                        .requestMatchers(HttpMethod.POST, "/api/affiliate/participations/**").hasRole("PUBLISHER")
                        .requestMatchers(HttpMethod.POST, "/api/affiliate/postbacks").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.PATCH, "/api/affiliate/commissions/**").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.GET, "/api/publishers/me").hasRole("PUBLISHER")
                        .requestMatchers(HttpMethod.GET, "/api/advertisers/me").hasRole("ADVERTISER")
                        .requestMatchers(HttpMethod.GET, "/api/publishers/**", "/api/advertisers/**").hasRole("ADMIN")
                        .requestMatchers("/error").permitAll()
                        .anyRequest().authenticated())
                .oauth2ResourceServer(resourceServer -> resourceServer.jwt(jwt -> jwt
                        .jwtAuthenticationConverter(jwtAuthenticationConverter())));
        return http.build();
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    Converter<Jwt, ? extends AbstractAuthenticationToken> jwtAuthenticationConverter() {
        return jwt -> {
            String role = jwt.getClaimAsString("role");
            Long accountId = Long.valueOf(jwt.getSubject());
            Number profileIdClaim = jwt.getClaim("profileId");
            Long profileId = profileIdClaim == null ? null : profileIdClaim.longValue();
            CurrentUser currentUser = new CurrentUser(accountId, profileId, role);
            var authorities = role == null ? List.<SimpleGrantedAuthority>of()
                    : List.of(new SimpleGrantedAuthority("ROLE_" + role));
            return new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
                    currentUser, jwt, authorities);
        };
    }
}
