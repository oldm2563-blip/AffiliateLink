package ma.youcode.affiliatelink.affiliate.repository;

import jakarta.persistence.LockModeType;
import ma.youcode.affiliatelink.affiliate.entity.Participation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface ParticipationRepository
        extends JpaRepository<Participation, Long> {

    boolean existsByPublisherIdAndCampaignId(Long publisherId, Long campaignId);

    /** Locks the link so that simultaneous clicks are checked for billing one after the other. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Participation p where p.affiliateCode = :affiliateCode")
    Optional<Participation> findByAffiliateCodeForUpdate(@Param("affiliateCode") String affiliateCode);

    Page<Participation> findByPublisherId(Long publisherId, Pageable pageable);

    @Modifying
    @Query("update Participation p set p.active = false where p.campaignId = :campaignId and p.active = true")
    int deactivateByCampaignId(@Param("campaignId") Long campaignId);
}
