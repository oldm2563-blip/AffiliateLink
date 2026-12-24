package ma.youcode.affiliatelink.common.exceptions;

/** The campaign budget cannot pay a new commission. Still answered as HTTP 409. */
public class BudgetEpuiseException extends BusinessRuleException {
    public BudgetEpuiseException(String message) {
        super(message);
    }
}
