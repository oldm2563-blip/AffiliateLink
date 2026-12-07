
package ma.youcode.affiliatelink.profile.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.util.Date;

@Service
public class JwtService {

    private final JwtProperties jwtProperties;
    private final SecretKey signingKey;

    public JwtService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
        this.signingKey = Keys.hmacShaKeyFor(
                Decoders.BASE64.decode(jwtProperties.secret())
        );
    }

    public String generateAccessToken(CustomUserDetails userDetails) {
        Date now = new Date();

        String role = userDetails.getAuthorities()
                .stream()
                .findFirst()
                .orElseThrow()
                .getAuthority();

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("role", role)
                .claim("tokenType", "access")
                .issuedAt(now)
                .expiration(new Date(
                        now.getTime() + jwtProperties.accessTokenExpiration()
                ))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    public String generateRefreshToken(CustomUserDetails userDetails) {
        Date now = new Date();

        return Jwts.builder()
                .subject(userDetails.getUsername())
                .claim("tokenType", "refresh")
                .issuedAt(now)
                .expiration(new Date(
                        now.getTime() + jwtProperties.refreshTokenExpiration()
                ))
                .signWith(signingKey, Jwts.SIG.HS256)
                .compact();
    }

    private Claims extractAllClaims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String extractUsername(String token) {
        return extractAllClaims(token).getSubject();
    }

    public boolean isTokenValid(
            String token,
            CustomUserDetails userDetails
    ) {
        try {
            Claims claims = extractAllClaims(token);

            return claims.getSubject().equals(userDetails.getUsername())
                    && "access".equals(
                    claims.get("tokenType", String.class)
            )
                    && userDetails.isEnabled();

        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public boolean isRefreshTokenValid(
            String token,
            CustomUserDetails userDetails
    ) {
        try {
            Claims claims = extractAllClaims(token);

            return claims.getSubject().equals(userDetails.getUsername())
                    && "refresh".equals(
                    claims.get("tokenType", String.class)
            )
                    && userDetails.isEnabled();

        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
