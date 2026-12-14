package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.entity.Conversion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;

import java.util.Optional;

public interface ConversionRepository extends JpaRepository<Conversion, Long> {
    Optional<Conversion> findByAdvertiserIdAndOrderNumber(
            Long advertiserId, String orderNumber);

    @Query("select c.click.participation.id as ownerId, count(c.id) as count " +
            "from Conversion c where c.click.participation.id in :ids group by c.click.participation.id")
    List<DashboardSimpleCountProjection> countByParticipationIds(@Param("ids") Collection<Long> ids);

    @Query("select c.click.participation.campaignId as ownerId, count(c.id) as count " +
            "from Conversion c where c.click.participation.campaignId in :ids group by c.click.participation.campaignId")
    List<DashboardSimpleCountProjection> countByCampaignIds(@Param("ids") Collection<Long> ids);
}
