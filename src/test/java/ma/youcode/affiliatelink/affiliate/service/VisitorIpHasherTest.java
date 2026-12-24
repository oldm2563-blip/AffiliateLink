package ma.youcode.affiliatelink.affiliate.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VisitorIpHasherTest {

    @Test
    void sameIpGivesTheSameHashOnlyWithTheSameSecret() {
        String hash = new VisitorIpHasher("secret-a").hash("203.0.113.7");

        assertThat(hash).hasSize(64).isEqualTo(new VisitorIpHasher("secret-a").hash("203.0.113.7"));
        assertThat(hash).isNotEqualTo(new VisitorIpHasher("secret-b").hash("203.0.113.7"));
    }

    @Test
    void refusesABlankSecret() {
        assertThatThrownBy(() -> new VisitorIpHasher(" ")).isInstanceOf(IllegalArgumentException.class);
    }
}
