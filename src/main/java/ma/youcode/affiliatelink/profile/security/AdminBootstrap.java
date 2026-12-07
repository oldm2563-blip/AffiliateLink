
package ma.youcode.affiliatelink.profile.security;

import lombok.extern.slf4j.Slf4j;
import ma.youcode.affiliatelink.profile.entities.Admin;
import ma.youcode.affiliatelink.profile.entities.Profile;
import ma.youcode.affiliatelink.profile.enums.Status;
import ma.youcode.affiliatelink.profile.repository.AdminRepository;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class AdminBootstrap implements CommandLineRunner {

    private final AdminRepository adminRepository;
    private final ProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;

    private final String email;
    private final String password;

    public AdminBootstrap(
            AdminRepository adminRepository,
            ProfileRepository profileRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap-admin.email:}") String email,
            @Value("${app.bootstrap-admin.password:}") String password
    ) {
        this.adminRepository = adminRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(String... args) {
        if (email.isBlank() || password.isBlank()) {
            log.info("Admin bootstrap skipped: credentials not configured.");
            return;
        }

        if (adminRepository.existsByEmail(email)) {
            log.info("Bootstrap admin already exists.");
            return;
        }

        Profile existingProfile =
                profileRepository.findByEmail(email).orElse(null);

        if (existingProfile != null) {
            throw new IllegalStateException(
                    "Bootstrap email already belongs to another profile."
            );
        }

        Admin admin = Admin.builder()
                .email(email)
                .passwordHash(passwordEncoder.encode(password))
                .status(Status.ACTIVE)
                .build();

        adminRepository.save(admin);

        log.info("Bootstrap admin created successfully.");
    }
}
