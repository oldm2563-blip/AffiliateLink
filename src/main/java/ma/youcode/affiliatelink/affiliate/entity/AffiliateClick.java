package ma.youcode.affiliatelink.affiliate.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "affiliate_clicks", indexes = {
        @Index(name = "idx_click_participation_ip_time",
                columnList = "participation_id, visitor_ip_hash, billable, clicked_at")
})
@Getter
@Setter
@NoArgsConstructor
public class AffiliateClick {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "click_id", nullable = false, unique = true, length = 36)
    private String clickId;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "participation_id", nullable = false)
    private Participation participation;

    @Column(name = "visitor_ip_hash", nullable = false, length = 64)
    private String visitorIpHash;

    @Column(nullable = false)
    private boolean billable;

    @Column(name = "clicked_at", nullable = false)
    private LocalDateTime clickedAt;

    @PrePersist
    void beforeInsert() {
        if (clickId == null) clickId = UUID.randomUUID().toString();
        if (clickedAt == null) clickedAt = LocalDateTime.now();
    }
}
