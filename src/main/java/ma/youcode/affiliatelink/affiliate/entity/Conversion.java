package ma.youcode.affiliatelink.affiliate.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.youcode.affiliatelink.affiliate.enums.ConversionType;

import java.time.LocalDateTime;
import java.math.BigDecimal;

@Entity
@Table(name = "affiliate_conversions",
        uniqueConstraints = @UniqueConstraint(
                name = "uk_conversion_advertiser_order",
                columnNames = {"advertiser_id", "order_number"}
        ),
        indexes = @Index(name = "idx_conversion_click", columnList = "click_id"))
@Getter
@Setter
@NoArgsConstructor
public class Conversion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "click_id", nullable = false)
    private AffiliateClick click;

    @Column(name = "advertiser_id", nullable = false)
    private Long advertiserId;

    @Column(name = "order_number", nullable = false, length = 120)
    private String orderNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "conversion_type", nullable = false, length = 20)
    private ConversionType conversionType;

    @Column(name = "sale_amount", precision = 12, scale = 2)
    private BigDecimal saleAmount;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        if (createdAt == null) createdAt = LocalDateTime.now();
    }
}
