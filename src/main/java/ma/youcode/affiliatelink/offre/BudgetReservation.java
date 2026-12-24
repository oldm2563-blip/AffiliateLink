package ma.youcode.affiliatelink.offre;

import java.math.BigDecimal;

public record BudgetReservation(BigDecimal remainingBudget, boolean exhausted) {}
