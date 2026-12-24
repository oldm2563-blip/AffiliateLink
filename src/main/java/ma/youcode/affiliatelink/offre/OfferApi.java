package ma.youcode.affiliatelink.offre;

import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Public API of the offre module (will be used by the future affiliate module). */
public interface OfferApi {

    Optional<CampaignInfo> getCampaign(Long campaignId);

    BudgetReservation reserveBudget(Long campaignId, BigDecimal amount);

    void releaseBudget(Long campaignId, BigDecimal amount);

    BigDecimal getRemainingBudget(Long campaignId);

    Page<CampaignInfo> getCampaignsForAdvertiser(Long advertiserId, Pageable pageable);
}

