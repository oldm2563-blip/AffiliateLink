package ma.youcode.affiliatelink.profile.security;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.profile.entities.Admin;
import ma.youcode.affiliatelink.profile.entities.Advertiser;
import ma.youcode.affiliatelink.profile.entities.Profile;
import ma.youcode.affiliatelink.profile.entities.Publisher;
import ma.youcode.affiliatelink.profile.enums.Status;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@RequiredArgsConstructor
public class CustomUserDetails implements UserDetails {

    private final Profile profile;

    @Override
    public String getUsername(){
        return profile.getEmail();
    }

    @Override
    public String getPassword(){
        return profile.getPasswordHash();
    }

    public Long getId() {
        return profile.getId();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {

        String role;

        if (profile instanceof Admin) {
            role = "ROLE_ADMIN";
        } else if (profile instanceof Advertiser) {
            role = "ROLE_ADVERTISER";
        } else if (profile instanceof Publisher) {
            role = "ROLE_PUBLISHER";
        } else {
            throw new IllegalStateException("Unknown profile type");
        }

        return List.of(new SimpleGrantedAuthority(role));
    }

    public boolean isEnabled(){
        return profile.getStatus() == Status.ACTIVE;
    }
}
