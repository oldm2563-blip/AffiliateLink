package ma.youcode.affiliatelink.offre.entities;

import ma.youcode.affiliatelink.offre.enums.CampaignStatus;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CampaignTest {

    private final LocalDate today = LocalDate.of(2026, 11, 10);

    private Campaign campaignIn(CampaignStatus status) {
        Campaign campaign = new Campaign();
        campaign.setEndDate(today.plusDays(30));
        switch (status) {
            case ACTIVE -> campaign.activate(today);
            case PAUSED -> {
                campaign.activate(today);
                campaign.pause();
            }
            case ENDED -> {
                campaign.activate(today);
                campaign.end();
            }
            case DRAFT -> { }
        }
        return campaign;
    }

    private void moveTo(Campaign campaign, CampaignStatus target) {
        switch (target) {
            case ACTIVE -> campaign.activate(today);
            case PAUSED -> campaign.pause();
            case ENDED -> campaign.end();
            case DRAFT -> throw new IllegalArgumentException("not a target");
        }
    }

    @Test
    void newCampaign_isDraft() {
        // Given / When
        Campaign campaign = new Campaign();

        // Then
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.DRAFT);
    }

    @ParameterizedTest
    @CsvSource({
            "DRAFT, ACTIVE",
            "PAUSED, ACTIVE",
            "ACTIVE, PAUSED",
            "ACTIVE, ENDED",
            "PAUSED, ENDED"
    })
    void allowedTransition_changesStatus(CampaignStatus from, CampaignStatus to) {
        // Given
        Campaign campaign = campaignIn(from);

        // When
        moveTo(campaign, to);

        // Then
        assertThat(campaign.getStatus()).isEqualTo(to);
    }

    @ParameterizedTest
    @CsvSource({
            "DRAFT, PAUSED",
            "DRAFT, ENDED",
            "ACTIVE, ACTIVE",
            "PAUSED, PAUSED",
            "ENDED, ACTIVE",
            "ENDED, PAUSED",
            "ENDED, ENDED"
    })
    void forbiddenTransition_throwsAndKeepsStatus(CampaignStatus from, CampaignStatus to) {
        // Given
        Campaign campaign = campaignIn(from);

        // When / Then
        assertThatThrownBy(() -> moveTo(campaign, to))
                .isInstanceOf(IllegalStateException.class);
        assertThat(campaign.getStatus()).isEqualTo(from);
    }

    @Test
    void activate_whenEndDateIsPassed_throws() {
        // Given
        Campaign campaign = new Campaign();
        campaign.setEndDate(today.minusDays(1));

        // When / Then
        assertThatThrownBy(() -> campaign.activate(today))
                .isInstanceOf(IllegalStateException.class);
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.DRAFT);
    }

    @Test
    void activate_whenEndDateIsToday_works() {
        // Given
        Campaign campaign = new Campaign();
        campaign.setEndDate(today);

        // When
        campaign.activate(today);

        // Then
        assertThat(campaign.getStatus()).isEqualTo(CampaignStatus.ACTIVE);
    }
}
