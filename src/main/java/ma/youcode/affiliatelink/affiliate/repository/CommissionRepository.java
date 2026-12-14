package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.enums.CommissionSourceType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.Optional;
import java.util.Collection;
import java.util.List;

public interface CommissionRepository extends JpaRepository<Commission, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from Commission c where c.id = :id")
    Optional<Commission> findByIdForUpdate(@Param("id") Long id);
    Optional<Commission> findBySourceTypeAndSourceId(CommissionSourceType sourceType, Long sourceId);
    Optional<Commission> findByConversionId(Long conversionId);

    @Query("select c.click.participation.id as ownerId, " +
            "sum(case when c.status = ma.youcode.affiliatelink.affiliate.enums.CommissionStatus.EN_ATTENTE then c.amount else 0 end) as pendingAmount, " +
            "sum(case when c.status = ma.youcode.affiliatelink.affiliate.enums.CommissionStatus.VALIDEE then c.amount else 0 end) as validatedAmount " +
            "from Commission c where c.click.participation.id in :ids group by c.click.participation.id")
    List<DashboardEarningsProjection> earningsByParticipationIds(@Param("ids") Collection<Long> ids);

    @Query("select c.campaignId as ownerId, " +
            "sum(case when c.status = ma.youcode.affiliatelink.affiliate.enums.CommissionStatus.EN_ATTENTE then c.amount else 0 end) as pendingAmount, " +
            "sum(case when c.status = ma.youcode.affiliatelink.affiliate.enums.CommissionStatus.VALIDEE then c.amount else 0 end) as validatedAmount " +
            "from Commission c where c.campaignId in :ids group by c.campaignId")
    List<DashboardEarningsProjection> earningsByCampaignIds(@Param("ids") Collection<Long> ids);

    @Query("select c from Commission c join fetch c.click cl join fetch cl.participation left join fetch c.conversion " +
            "where cl.participation.id in :ids and c.status = ma.youcode.affiliatelink.affiliate.enums.CommissionStatus.REFUSEE")
    List<Commission> refusedByParticipationIds(@Param("ids") Collection<Long> ids);

    @Query("select c from Commission c join fetch c.click cl join fetch cl.participation left join fetch c.conversion " +
            "where c.campaignId in :ids and c.status = ma.youcode.affiliatelink.affiliate.enums.CommissionStatus.REFUSEE")
    List<Commission> refusedByCampaignIds(@Param("ids") Collection<Long> ids);
}
