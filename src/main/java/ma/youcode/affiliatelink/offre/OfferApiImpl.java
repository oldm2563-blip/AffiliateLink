package ma.youcode.affiliatelink.offre;

import lombok.RequiredArgsConstructor;
import ma.youcode.affiliatelink.common.exceptions.BudgetEpuiseException;
import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.exceptions.ResourcesNotFoundException;
import ma.youcode.affiliatelink.offre.dto.CampaignMapper;
import ma.youcode.affiliatelink.offre.entities.Campaign;
import ma.youcode.affiliatelink.offre.enums.CampaignStatus;
import ma.youcode.affiliatelink.offre.repository.CampaignRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.Optional;
import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
class OfferApiImpl implements OfferApi {

    private final CampaignRepository campaignRepository;
    private final CampaignMapper campaignMapper;

    @Override
    @Transactional(readOnly = true)
    public Optional<CampaignInfo> getCampaign(Long campaignId) {
        return campaignRepository.findById(campaignId).map(campaignMapper::toInfo);
    }

    @Override
    @Transactional
    public BudgetReservation reserveBudget(Long campaignId, BigDecimal amount) {
        Campaign campaign = campaignRepository.findByIdForUpdate(campaignId)
                .orElseThrow(() -> new ResourcesNotFoundException("Campaign not found"));
        if (campaign.getStatus() != CampaignStatus.ACTIVE) {
            throw new BusinessRuleException("Campaign is not active");
        }
        if (amount == null || amount.signum() <= 0) {
            throw new BusinessRuleException("Commission amount must be positive");
        }
        BigDecimal remaining = campaign.getBudget().subtract(campaign.getReservedBudget());
        if (remaining.compareTo(amount) < 0) {
            throw new BudgetEpuiseException("Campaign budget is insufficient");
        }
        BigDecimal reserved = campaign.getReservedBudget().add(amount);
        campaign.setReservedBudget(reserved);
        BigDecimal after = campaign.getBudget().subtract(reserved);
        return new BudgetReservation(after, after.compareTo(amount) < 0);
    }

    @Override
    @Transactional
    public void releaseBudget(Long campaignId, BigDecimal amount) {
        Campaign campaign = campaignRepository.findByIdForUpdate(campaignId)
                .orElseThrow(() -> new ResourcesNotFoundException("Campaign not found"));
        if (amount == null || amount.signum() <= 0 || campaign.getReservedBudget().compareTo(amount) < 0) {
            throw new BusinessRuleException("Invalid campaign budget release");
        }
        campaign.setReservedBudget(campaign.getReservedBudget().subtract(amount));
    }

    @Override
    @Transactional(readOnly = true)
    public BigDecimal getRemainingBudget(Long campaignId) {
        Campaign campaign = campaignRepository.findById(campaignId)
                .orElseThrow(() -> new ResourcesNotFoundException("Campaign not found"));
        return campaign.getBudget().subtract(campaign.getReservedBudget());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<CampaignInfo> getCampaignsForAdvertiser(Long advertiserId, Pageable pageable) {
        return campaignRepository.findByOffre_AdvertiserId(advertiserId, pageable)
                .map(campaignMapper::toInfo);
    }
}
