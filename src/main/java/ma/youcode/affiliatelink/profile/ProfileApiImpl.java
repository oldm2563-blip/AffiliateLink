package ma.youcode.affiliatelink.profile;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.profile.entities.Advertiser;
import ma.youcode.affiliatelink.profile.entities.Publisher;
import ma.youcode.affiliatelink.profile.entities.Profile;
import ma.youcode.affiliatelink.profile.repository.ProfileRepository;
import ma.youcode.affiliatelink.profile.enums.Niche;
import ma.youcode.affiliatelink.profile.enums.Status;
import ma.youcode.affiliatelink.profile.repository.AdvertiserRepository;
import ma.youcode.affiliatelink.profile.repository.PublisherRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
    class ProfileApiImpl implements ProfileApi {

    private final AdvertiserRepository advertiserRepository;
    private final PublisherRepository publisherRepository;
    private final ProfileRepository profileRepository;

    @Override
    @Transactional(readOnly = true)
    public boolean advertiserExists(Long advertiserId) {
        return advertiserRepository.existsById(advertiserId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActiveAdvertiser(Long advertiserId) {
        return advertiserRepository.findById(advertiserId)
                .map(Advertiser::getStatus)
                .filter(Status.ACTIVE::equals)
                .isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActivePublisher(Long publisherId) {
        return publisherRepository.findById(publisherId)
                .map(Publisher::getStatus)
                .filter(Status.ACTIVE::equals)
                .isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> findActivePublisherEmails() {
        return publisherRepository.findByStatus(Status.ACTIVE).stream()
                .map(Publisher::getEmail)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean emailExists(String email) {
        return profileRepository.findByEmail(email).isPresent();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isActive(Long profileId) {
        return profileRepository.findById(profileId)
                .map(Profile::getStatus)
                .filter(Status.ACTIVE::equals)
                .isPresent();
    }

    @Override
    @Transactional
    public Long createAdvertiser(String email, String passwordHash, String companyName, String sector, String website) {
        Advertiser advertiser = Advertiser.builder()
                .email(email).passwordHash(passwordHash).companyName(companyName)
                .sector(sector).website(website).build();
        return advertiserRepository.save(advertiser).getId();
    }

    @Override
    @Transactional
    public Long createPublisher(String email, String passwordHash, String firstName, String lastName,
                               Niche niche, String bio, String country) {
        Publisher publisher = Publisher.builder()
                .email(email).passwordHash(passwordHash).firstName(firstName).lastName(lastName)
                .niche(niche).bio(bio).country(country).build();
        return publisherRepository.save(publisher).getId();
    }
}
