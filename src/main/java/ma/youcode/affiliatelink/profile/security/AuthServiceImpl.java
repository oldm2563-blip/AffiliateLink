
package ma.youcode.affiliatelink.profile.security;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.profile.dto.request.LoginFormDTO;
import ma.youcode.affiliatelink.profile.dto.request.RefreshTokenRequestDTO;
import ma.youcode.affiliatelink.profile.dto.response.AuthResponseDTO;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    @Override
    public AuthResponseDTO login(LoginFormDTO dto) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        dto.email(),
                        dto.password()
                )
        );

        CustomUserDetails userDetails =
                (CustomUserDetails) authentication.getPrincipal();

        String accessToken = jwtService.generateAccessToken(userDetails);
        String refreshToken = jwtService.generateRefreshToken(userDetails);

        return new AuthResponseDTO(accessToken, refreshToken, "Bearer");
    }

    @Override
    public AuthResponseDTO refresh(RefreshTokenRequestDTO dto) {
        String refreshToken = dto.refreshToken();

        String email = jwtService.extractUsername(refreshToken);

        UserDetails userDetails =
                userDetailsService.loadUserByUsername(email);

        if (!(userDetails instanceof CustomUserDetails customUserDetails)
                || !jwtService.isRefreshTokenValid(
                refreshToken, customUserDetails)) {
            throw new IllegalArgumentException("Invalid refresh token");
        }

        String newAccessToken =
                jwtService.generateAccessToken(customUserDetails);

        return new AuthResponseDTO(
                newAccessToken,
                refreshToken,
                "Bearer"
        );
    }
}
