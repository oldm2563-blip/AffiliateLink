package ma.youcode.affiliatelink.profile;

import java.util.List;
import java.util.Optional;

public interface ProfileApi {

    boolean advertiserExists(Long advertiserId);

    boolean isActiveAdvertiser(Long advertiserId);

    boolean isActivePublisher(Long publisherId);

    List<String> findActivePublisherEmails();

//    Optional<ProfileApi> findByEmail();
}
