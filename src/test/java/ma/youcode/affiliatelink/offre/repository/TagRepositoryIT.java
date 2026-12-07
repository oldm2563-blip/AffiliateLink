package ma.youcode.affiliatelink.offre.repository;

import ma.youcode.affiliatelink.AbstractMySqlIT;
import ma.youcode.affiliatelink.offre.entities.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class TagRepositoryIT extends AbstractMySqlIT {

    @Autowired
    private TagRepository tagRepository;

    @Test
    void findByNameIgnoreCase_findsTagWhateverTheCase() {
        // Given
        Tag tag = new Tag();
        tag.setName("java");
        tagRepository.save(tag);

        // When / Then
        assertThat(tagRepository.findByNameIgnoreCase("JAVA")).isPresent();
    }

    @Test
    void findByNameIgnoreCase_returnsEmpty_whenTagDoesNotExist() {
        assertThat(tagRepository.findByNameIgnoreCase("unknown")).isEmpty();
    }
}
