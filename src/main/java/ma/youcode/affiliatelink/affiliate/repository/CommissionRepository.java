package ma.youcode.affiliatelink.affiliate.repository;

import ma.youcode.affiliatelink.affiliate.entity.Commission;
import ma.youcode.affiliatelink.affiliate.enums.CommissionSourceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface CommissionRepository extends JpaRepository<Commission, Long> {
    Optional<Commission> findBySourceTypeAndSourceId(CommissionSourceType sourceType, Long sourceId);
    Optional<Commission> findByConversionId(Long conversionId);
}
