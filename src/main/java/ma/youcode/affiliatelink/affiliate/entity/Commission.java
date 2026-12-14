package ma.youcode.affiliatelink.affiliate.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.youcode.affiliatelink.affiliate.enums.CommissionSourceType;
import ma.youcode.affiliatelink.affiliate.enums.CommissionStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "affiliate_commissions", uniqueConstraints = @UniqueConstraint(
        name = "uk_commission_source", columnNames = {"source_type", "source_id"}))
@Getter
@Setter
@NoArgsConstructor
public class Commission {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "click_id", nullable = false)
    private AffiliateClick click;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "conversion_id", unique = true)
    private Conversion conversion;

    @Column(name = "campaign_id", nullable = false)
    private Long campaignId;

    @Column(name = "advertiser_id", nullable = false)
    private Long advertiserId;

    @Column(name = "publisher_id", nullable = false)
    private Long publisherId;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    private CommissionSourceType sourceType;

    @Column(name = "source_id", nullable = false)
    private Long sourceId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CommissionStatus status = CommissionStatus.EN_ATTENTE;

    @Column(name = "refusal_reason", length = 500)
    private String refusalReason;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void beforeInsert() { if (createdAt == null) createdAt = LocalDateTime.now(); }
}
