package ma.youcode.affiliatelink.offre.repository;

import ma.youcode.affiliatelink.AbstractMySqlIT;
import ma.youcode.affiliatelink.offre.entities.Offre;
import ma.youcode.affiliatelink.offre.entities.Tag;
import ma.youcode.affiliatelink.offre.enums.Niche;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
class OffreRepositoryIT extends AbstractMySqlIT {

    private static final Pageable FIRST_PAGE = PageRequest.of(0, 10, Sort.by("title"));

    @Autowired
    private OffreRepository offreRepository;
    @Autowired
    private TagRepository tagRepository;

    // Given (for every test): 3 offers
    //   "Gaming Phone"  TECH   advertiser 1  tag java
    //   "Laptop"        TECH   advertiser 2  tag spring
    //   "Pizza Deal"    FOOD   advertiser 1  no tag
    @BeforeEach
    void saveThreeOffers() {
        Tag java = newTag("java");
        Tag spring = newTag("spring");
        offreRepository.save(newOffre("Gaming Phone", Niche.TECH, 1L, java));
        offreRepository.save(newOffre("Laptop", Niche.TECH, 2L, spring));
        offreRepository.save(newOffre("Pizza Deal", Niche.FOOD, 1L));
    }

    private Tag newTag(String name) {
        Tag tag = new Tag();
        tag.setName(name);
        return tagRepository.save(tag);
    }

    private Offre newOffre(String title, Niche niche, Long advertiserId, Tag... tags) {
        Offre offre = new Offre();
        offre.setTitle(title);
        offre.setDescription("Description");
        offre.setLandingUrl("https://shop.com");
        offre.setNiche(niche);
        offre.setAdvertiserId(advertiserId);
        offre.getTags().addAll(List.of(tags));
        return offre;
    }

    private List<String> titles(Page<Offre> page) {
        return page.getContent().stream().map(Offre::getTitle).toList();
    }

    // ---------- search ----------

    @Test
    void search_byNicheOnly() {
        Page<Offre> result = offreRepository.searchOffres(Niche.FOOD, null, null, null, FIRST_PAGE);

        assertThat(titles(result)).containsExactly("Pizza Deal");
    }

    @Test
    void search_byAdvertiserOnly() {
        Page<Offre> result = offreRepository.searchOffres(null, 2L, null, null, FIRST_PAGE);

        assertThat(titles(result)).containsExactly("Laptop");
    }

    @Test
    void search_byTagOnly_ignoringCase() {
        Page<Offre> result = offreRepository.searchOffres(null, null, "JAVA", null, FIRST_PAGE);

        assertThat(titles(result)).containsExactly("Gaming Phone");
    }

    @Test
    void search_byKeywordOnly_ignoringCase() {
        Page<Offre> result = offreRepository.searchOffres(null, null, null, "pHoNe", FIRST_PAGE);

        assertThat(titles(result)).containsExactly("Gaming Phone");
    }

    @Test
    void search_withCombinedCriteria() {
        Page<Offre> result = offreRepository.searchOffres(Niche.TECH, 1L, null, "phone", FIRST_PAGE);

        assertThat(titles(result)).containsExactly("Gaming Phone");
    }

    @Test
    void search_withNoCriteria_returnsEverything() {
        Page<Offre> result = offreRepository.searchOffres(null, null, null, null, FIRST_PAGE);

        assertThat(result.getTotalElements()).isEqualTo(3);
    }

    // ---------- pagination and sort ----------

    @Test
    void search_returnsTheRequestedPage() {
        Pageable secondPage = PageRequest.of(1, 2, Sort.by("title"));

        Page<Offre> result = offreRepository.searchOffres(null, null, null, null, secondPage);

        assertThat(titles(result)).containsExactly("Pizza Deal");
        assertThat(result.getTotalElements()).isEqualTo(3);
        assertThat(result.getTotalPages()).isEqualTo(2);
    }

    @Test
    void search_sortsByTitleAscending() {
        Page<Offre> result = offreRepository.searchOffres(null, null, null, null,
                PageRequest.of(0, 10, Sort.by("title").ascending()));

        assertThat(titles(result)).containsExactly("Gaming Phone", "Laptop", "Pizza Deal");
    }

    @Test
    void search_sortsByTitleDescending() {
        Page<Offre> result = offreRepository.searchOffres(null, null, null, null,
                PageRequest.of(0, 10, Sort.by("title").descending()));

        assertThat(titles(result)).containsExactly("Pizza Deal", "Laptop", "Gaming Phone");
    }
}
