package ma.youcode.affiliatelink.profile;

import java.util.List;
import ma.youcode.affiliatelink.profile.enums.Niche;

public interface ProfileApi {

    boolean advertiserExists(Long advertiserId);

    boolean isActiveAdvertiser(Long advertiserId);

    boolean isActivePublisher(Long publisherId);

    List<String> findActivePublisherEmails();

    boolean emailExists(String email);

    boolean isActive(Long profileId);

    Long createAdvertiser(String email, String passwordHash, String companyName, String sector, String website);

    Long createPublisher(String email, String passwordHash, String firstName, String lastName,
                         Niche niche, String bio, String country);

}
