package ma.youcode.affiliatelink.common.observability;

/**
 * Why a postback was refused. Used as the {@code raison} tag of {@code affiliate.postbacks}:
 * a closed list keeps the tag cardinality low (never the exception message).
 */
public enum RaisonRefus {
    /** The clickId is unknown (or no longer linked to a campaign). */
    CLIC_INCONNU,
    /** The click belongs to a campaign of another advertiser. */
    AUTRE_MARQUE,
    /** The click is older than the attribution window. */
    FENETRE_DEPASSEE,
    /** The conversion type (or its data) does not match the campaign payout model. */
    TYPE_INCOMPATIBLE,
    /** The campaign budget cannot pay the commission. */
    BUDGET_EPUISE,
    /** Not refused (accepted or duplicate). */
    AUCUNE
}
