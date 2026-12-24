package ma.youcode.affiliatelink.affiliate.repository;

public interface DashboardCountProjection {
    Long getOwnerId();
    Long getCount();
    Long getBillableCount();
    Long getNonBillableCount();
}
