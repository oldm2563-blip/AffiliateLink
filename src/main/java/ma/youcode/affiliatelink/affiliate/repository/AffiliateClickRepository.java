package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.entity.AffiliateClick;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;

public interface AffiliateClickRepository extends JpaRepository<AffiliateClick, Long> {
    java.util.Optional<AffiliateClick> findByClickId(String clickId);

    boolean existsByParticipationIdAndVisitorIpHashAndBillableTrueAndClickedAtAfter(
            Long participationId, String visitorIpHash, LocalDateTime since);
}
