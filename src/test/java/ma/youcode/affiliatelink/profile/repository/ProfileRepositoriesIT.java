package ma.youcode.affiliatelink.profile.repository;

import ma.youcode.affiliatelink.AbstractMySqlIT;
import ma.youcode.affiliatelink.profile.entities.Advertiser;
import ma.youcode.affiliatelink.profile.entities.Publisher;
import ma.youcode.affiliatelink.profile.enums.Niche;
import ma.youcode.affiliatelink.profile.enums.Status;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class ProfileRepositoriesIT extends AbstractMySqlIT {

    @Autowired
    private AdvertiserRepository advertiserRepository;
    @Autowired
    private PublisherRepository publisherRepository;

    private Advertiser saveAdvertiser(String email, Status status) {
        return advertiserRepository.save(Advertiser.builder()
                .email(email).passwordHash("$2a$10$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ012").companyName("Company " + email).sector("Tech")
                .website("https://acme.com").status(status).build());
    }

    private Publisher savePublisher(String email, Status status) {
        return publisherRepository.save(Publisher.builder()
                .email(email).passwordHash("$2a$10$abcdefghijklmnopqrstuuABCDEFGHIJKLMNOPQRSTUVWXYZ012").firstName("Sara").lastName("Alami").niche(Niche.TECH)
                .bio("Bio").country("Morocco").status(status).build());
    }

    @Test
    void savedProfile_hasStatusPendingByDefault() {
        // Given / When
        Advertiser saved = advertiserRepository.save(Advertiser.builder()
                .email("new@acme.com").passwordHash("test-password-hash")
                .companyName("New").sector("Tech").website("https://acme.com").build());

        // Then
        assertThat(saved.getStatus()).isEqualTo(Status.PENDING);
    }

    @Test
    void existsByEmail_isTrueOnlyForAnExistingEmail() {
        // Given
        saveAdvertiser("ads@acme.com", Status.PENDING);

        // When / Then
        assertThat(advertiserRepository.existsByEmail("ads@acme.com")).isTrue();
        assertThat(advertiserRepository.existsByEmail("other@acme.com")).isFalse();
    }

    @Test
    void existsByIdAndStatus_checksTheStatus() {
        // Given
        Advertiser active = saveAdvertiser("ads@acme.com", Status.ACTIVE);

        // When / Then
        assertThat(advertiserRepository.existsByIdAndStatus(active.getId(), Status.ACTIVE)).isTrue();
        assertThat(advertiserRepository.existsByIdAndStatus(active.getId(), Status.SUSPENDED)).isFalse();
    }

    @Test
    void findByStatus_returnsOnlyPublishersWithThatStatus() {
        // Given
        savePublisher("active@mail.com", Status.ACTIVE);
        savePublisher("pending@mail.com", Status.PENDING);

        // When
        var result = publisherRepository.findByStatus(Status.ACTIVE);

        // Then
        assertThat(result).extracting(Publisher::getEmail).containsExactly("active@mail.com");
    }
}
