package ma.youcode.affiliatelink.affiliate.service;

import ma.youcode.affiliatelink.common.exceptions.BusinessRuleException;
import ma.youcode.affiliatelink.common.observability.RaisonRefus;

/** A business refusal of a postback that carries its {@link RaisonRefus}. Answered as HTTP 409. */
public class PostbackRefusedException extends BusinessRuleException {

    private final RaisonRefus raison;

    public PostbackRefusedException(RaisonRefus raison, String message) {
        super(message);
        this.raison = raison;
    }

    public RaisonRefus raison() {
        return raison;
    }
}
