
package ma.youcode.affiliatelink.profile.security;

import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@EnableMethodSecurity
@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final AuthenticationProvider authenticationProvider;

    @Bean
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration configuration
    ) throws Exception {
        return configuration.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
                .csrf(csrf -> csrf.disable())

                .sessionManagement(session ->
                        session.sessionCreationPolicy(SessionCreationPolicy.STATELESS)
                )

                .authenticationProvider(authenticationProvider)

                .authorizeHttpRequests(auth -> auth

                        // Public authentication and registration
                        .requestMatchers(HttpMethod.POST,
                                "/api/auth/login",
                                "/api/auth/refresh",
                                "/api/publishers",
                                "/api/advertisers"
                        ).permitAll()
                        // Public reading
                        .requestMatchers(HttpMethod.GET,
                                "/r/**",
                                "/api/publishers/**",
                                "/api/advertisers/**",
                                "/api/offres",
                                "/api/offres/**",
                                "/api/campaigns"
                        ).permitAll()

                        // Admin only
                        .requestMatchers("/api/admin/**")
                        .hasRole("ADMIN")

                        // Advertisers only
                        .requestMatchers(HttpMethod.POST, "/api/offres")
                        .hasRole("ADVERTISER")

                        // Advertisers and admins
                        .requestMatchers(HttpMethod.POST,
                                "/api/offres/*/campaigns"
                        ).hasAnyRole("ADVERTISER", "ADMIN")

                        .requestMatchers(HttpMethod.PUT, "/api/offres/**")
                        .hasAnyRole("ADVERTISER", "ADMIN")

                        .requestMatchers(HttpMethod.PATCH,
                                "/api/campaigns/*/status"
                        ).hasAnyRole("ADVERTISER", "ADMIN")

                        // Everything else requires authentication
                        .anyRequest().authenticated()
                )

                .addFilterBefore(
                        jwtAuthenticationFilter,
                        UsernamePasswordAuthenticationFilter.class
                );

        return http.build();
    }
}
