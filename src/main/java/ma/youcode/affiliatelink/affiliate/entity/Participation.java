package ma.youcode.affiliatelink.affiliate.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(
        name = "participations",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_participation_publisher_campaign",
                        columnNames = {"publisher_id", "campaign_id"}
                ),
                @UniqueConstraint(
                        name = "uk_participation_affiliate_code",
                        columnNames = "affiliate_code"
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
public class Participation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "publisher_id", nullable = false)
    private Long publisherId;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "affiliate_code", nullable = false, length = 36)
    private String affiliateCode;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
