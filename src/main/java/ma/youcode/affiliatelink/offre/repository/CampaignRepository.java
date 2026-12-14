package ma.youcode.affiliatelink.offre.repository;

import ma.youcode.affiliatelink.offre.entities.Campaign;
import ma.youcode.affiliatelink.offre.enums.CampaignStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Campaign c where c.id = :id")
    java.util.Optional<Campaign> findByIdForUpdate(@Param("id") Long id);

    Page<Campaign> findByStatus(CampaignStatus status, Pageable pageable);

    Page<Campaign> findByOffre_AdvertiserId(Long advertiserId, Pageable pageable);

    List<Campaign> findByOffre_IdAndStatus(Long offreId, CampaignStatus status);

    List<Campaign> findByOffre_AdvertiserIdAndStatus(Long advertiserId, CampaignStatus status);
}
