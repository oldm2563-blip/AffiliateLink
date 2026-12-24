package ma.youcode.affiliatelink.security.service;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.common.exceptions.EmailAlreadyExistsException;
import ma.youcode.affiliatelink.profile.ProfileApi;
import ma.youcode.affiliatelink.security.dto.request.LoginReqDto;
import ma.youcode.affiliatelink.security.dto.request.RefreshTokenReqDto;
import ma.youcode.affiliatelink.security.dto.request.RegisterAdvertiserReqDto;
import ma.youcode.affiliatelink.security.dto.request.RegisterPublisherReqDto;
import ma.youcode.affiliatelink.security.dto.response.AuthResDto;
import ma.youcode.affiliatelink.security.entity.RefreshToken;
import ma.youcode.affiliatelink.security.entity.UserAccount;
import ma.youcode.affiliatelink.security.enums.Role;
import ma.youcode.affiliatelink.security.repository.UserAccountRepository;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserAccountRepository userRepository;
    private final RefreshTokenService refreshTokenService;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final ProfileApi profileApi;
    private final AuthenticationManager authenticationManager;

    @Transactional
    public void registerAdvertiser(RegisterAdvertiserReqDto dto) {
        ensureEmailAvailable(dto.email());
        String passwordHash = passwordEncoder.encode(dto.password());
        Long profileId = profileApi.createAdvertiser(dto.email(), passwordHash,
                dto.companyName(), dto.sector(), dto.website());
        saveAccount(dto.email(), passwordHash, Role.ADVERTISER, profileId);
    }

    @Transactional
    public void registerPublisher(RegisterPublisherReqDto dto) {
        ensureEmailAvailable(dto.email());
        String passwordHash = passwordEncoder.encode(dto.password());
        Long profileId = profileApi.createPublisher(dto.email(), passwordHash,
                dto.firstName(), dto.lastName(), dto.niche(), dto.bio(), dto.country());
        saveAccount(dto.email(), passwordHash, Role.PUBLISHER, profileId);
    }

    @Transactional
    public AuthResDto login(LoginReqDto dto) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(dto.email(), dto.password()));
        UserAccount user = userRepository.findByEmail(dto.email()).orElseThrow();
        return tokensFor(user);
    }

    @Transactional
    public AuthResDto refresh(RefreshTokenReqDto dto) {
        RefreshToken oldToken = refreshTokenService.verify(dto.refreshToken());
        oldToken.setRevoked(true);
        UserAccount user = oldToken.getUser();
        if (user.getRole() != Role.ADMIN
                && (user.getProfileId() == null || !profileApi.isActive(user.getProfileId()))) {
            throw new DisabledException("Account is not active");
        }
        return tokensFor(user);
    }

    @Transactional
    public void logout(RefreshTokenReqDto dto) {
        refreshTokenService.revoke(dto.refreshToken());
    }

    private AuthResDto tokensFor(UserAccount user) {
        return new AuthResDto(jwtService.generateAccessToken(user),
                refreshTokenService.create(user).getToken(), "Bearer");
    }

    private void ensureEmailAvailable(String email) {
        if (userRepository.existsByEmail(email) || profileApi.emailExists(email)) {
            throw new EmailAlreadyExistsException("Email is already in use");
        }
    }

    private void saveAccount(String email, String passwordHash, Role role, Long profileId) {
        userRepository.save(UserAccount.builder()
                .email(email).password(passwordHash).role(role).profileId(profileId).build());
    }
}
