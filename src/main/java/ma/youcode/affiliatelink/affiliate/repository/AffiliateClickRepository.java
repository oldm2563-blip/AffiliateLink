package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.entity.AffiliateClick;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Collection;
import java.util.List;

import java.time.LocalDateTime;

public interface AffiliateClickRepository extends JpaRepository<AffiliateClick, Long> {
    java.util.Optional<AffiliateClick> findByClickId(String clickId);

    boolean existsByParticipationIdAndVisitorIpHashAndBillableTrueAndClickedAtAfter(
            Long participationId, String visitorIpHash, LocalDateTime since);

    @Query("select c.participation.id as ownerId, count(c.id) as count, " +
            "sum(case when c.billable = true then 1 else 0 end) as billableCount, " +
            "sum(case when c.billable = false then 1 else 0 end) as nonBillableCount " +
            "from AffiliateClick c where c.participation.id in :ids group by c.participation.id")
    List<DashboardCountProjection> countByParticipationIds(@Param("ids") Collection<Long> ids);

    @Query("select c.participation.campaignId as ownerId, count(c.id) as count, " +
            "sum(case when c.billable = true then 1 else 0 end) as billableCount, " +
            "sum(case when c.billable = false then 1 else 0 end) as nonBillableCount " +
            "from AffiliateClick c where c.participation.campaignId in :ids group by c.participation.campaignId")
    List<DashboardCountProjection> countByCampaignIds(@Param("ids") Collection<Long> ids);
}
