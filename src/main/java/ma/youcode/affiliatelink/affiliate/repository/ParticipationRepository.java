package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.entity.Participation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;

public interface ParticipationRepository
        extends JpaRepository<Participation, Long> {

    boolean existsByPublisherIdAndCampaignId(Long publisherId, Long campaignId);

    Optional<Participation> findByAffiliateCode(String affiliateCode);

    Page<Participation> findByPublisherId(Long publisherId, Pageable pageable);
}
