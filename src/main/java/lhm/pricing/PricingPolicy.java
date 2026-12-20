package lhm.pricing;

/**
 * The <b>Implementor</b> of the Bridge pattern (A1 Task 4, Figure 4).
 *
 * <p>A pricing policy turns the base amount of a charge into the amount that
 * the payer is charged. The charges (the Abstraction side) hold a reference to
 * a PricingPolicy and call {@link #applyPricing} without knowing which concrete
 * policy they have. New payment arrangements, such as a corporate scheme, can be
 * added as new implementing classes without changing any charge class.</p>
 *
 * <p>In the A1 component model (Figure 7) this interface is also the interface
 * between the TreatmentCharging component and the two pricing components.</p>
 *
 * <p>OCL contract (see {@code OclConstraint.PRE_APPLY_PRICING}):
 * {@code pre: baseAmount >= 0 and category->notEmpty()}. Each implementation
 * adds its own post-condition.</p>
 */
public interface PricingPolicy {

    /**
     * Prices a base amount for this payer. This is the "OperationImpl" of the pattern.
     *
     * @param baseAmount the amount worked out by the charge, not negative
     * @param category   the kind of charge, used to look up any surcharge
     * @return the amount to be charged, never below {@code baseAmount}
     */
    double applyPricing(double baseAmount, ChargeCategory category);
}
