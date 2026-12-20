package lhm.charging;

import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;
import lhm.pricing.ChargeCategory;
import lhm.pricing.PricingPolicy;

/**
 * The <b>Abstraction</b> of the Bridge pattern: one treatment item to be charged
 * in a cost estimate (A1 Figure 4).
 *
 * <p>The amount of a charge varies in two independent directions (A1 section 5.1):</p>
 * <ol>
 *   <li>the <i>kind</i> of item, handled by inheritance: each subclass
 *       (a <b>RefinedAbstraction</b>) supplies {@link #calculateBaseAmount()} and
 *       {@link #getCategory()};</li>
 *   <li><i>who pays</i>, handled by delegation: the charge holds a
 *       {@link PricingPolicy} (the <b>Implementor</b>) and passes the base
 *       amount to it in {@link #calculateAmount()}.</li>
 * </ol>
 * <p>The reference from this class to PricingPolicy is the "bridge". Three kinds
 * of charge and two pricing policies need five classes instead of six combined
 * ones such as InsuredOperationCharge.</p>
 *
 * <p>Object-oriented principles shown here: <b>abstraction</b> (the class is
 * abstract and states what every charge can do), <b>encapsulation</b> (private
 * fields; the charge number can be set once only), <b>inheritance</b>
 * (subclasses inherit chargeNumber and description) and <b>polymorphism</b>
 * ({@code calculateAmount()} calls whichever {@code calculateBaseAmount()} the
 * object's subclass provides).</p>
 */
public abstract class TreatmentCharge {

    /** 0 means "not yet part of an estimate"; an estimate assigns 1, 2, 3, ... (INV6). */
    private int chargeNumber;
    private final String description;
    /** The bridge to the implementor; multiplicity 1 once the charge is in an estimate. */
    private PricingPolicy pricingPolicy;

    /**
     * @param description what the charge is for; must not be blank (INV13)
     * @throws lhm.ocl.InvariantViolationException if the description is blank
     */
    protected TreatmentCharge(String description) {
        Contract.invariant(Contract.hasText(description), OclConstraint.INV_CHARGE_DESCRIPTION);
        this.description = description.trim();
    }

    /**
     * The <b>Operation</b> of the Bridge pattern: the amount the payer is charged.
     *
     * <p>It is a template: the steps are fixed here (final), and the varying
     * parts are delegated to the subclass (base amount and category) and to the
     * pricing policy (the payer's pricing).</p>
     *
     * <p>OCL PRE15 {@code self.pricingPolicy->notEmpty()};
     * OCL POST15 {@code result = self.pricingPolicy.applyPricing(...) and result >= self.calculateBaseAmount()}.</p>
     *
     * @return the priced amount of this charge
     */
    public final double calculateAmount() {
        Contract.require(pricingPolicy != null, OclConstraint.PRE_PRICING_POLICY_SET);

        double baseAmount = calculateBaseAmount();                            // polymorphic call
        double result = pricingPolicy.applyPricing(baseAmount, getCategory()); // call across the bridge

        Contract.ensure(result >= baseAmount - Contract.TOLERANCE, OclConstraint.POST_AMOUNT_PRICED);
        return result;
    }

    /**
     * Works out the amount before the payer's pricing is applied. Each kind of
     * charge does this differently (OCL POST19). It is protected because only
     * this class needs to call it (A1 section 5.2, change 3).
     */
    protected abstract double calculateBaseAmount();

    /** @return the kind of charge, passed to the pricing policy as data. */
    public abstract ChargeCategory getCategory();

    /**
     * Links the charge to the pricing for its payer. Called by the system class
     * when the charge is added (A1 section 5.2, change 4).
     *
     * <p>OCL PRE16 {@code policy->notEmpty() and self.chargeNumber = 0}. The
     * second part was added during the A2 evaluation: without it, code outside
     * the system class could re-wire a charge that is already in an estimate and
     * silently change an agreed total. The policy can still be swapped freely
     * before the charge joins an estimate, which is what the Bridge demonstration
     * in {@code Main} does.</p>
     */
    public void setPricingPolicy(PricingPolicy policy) {
        Contract.require(policy != null && chargeNumber == 0, OclConstraint.PRE_SET_PRICING_POLICY);
        this.pricingPolicy = policy;
    }

    /**
     * Gives the charge its number within an estimate. Called only by
     * CostEstimate.addCharge(). It is public only because CostEstimate is in
     * another package; it can be used once, so a charge cannot belong to two
     * estimates (composition).
     *
     * @throws IllegalStateException    if the charge already has a number
     * @throws IllegalArgumentException if the number is below 1
     */
    public void assignChargeNumber(int number) {
        if (chargeNumber != 0) {
            throw new IllegalStateException("Charge already belongs to an estimate as number " + chargeNumber);
        }
        if (number < 1) {
            throw new IllegalArgumentException("Charge numbers start at 1");
        }
        this.chargeNumber = number;
    }

    /**
     * Read-only access to the base amount, for display. The calculation itself
     * stays protected so that only {@link #calculateAmount()} drives pricing.
     */
    public final double getBaseAmount() {
        return calculateBaseAmount();
    }

    public int getChargeNumber() {
        return chargeNumber;
    }

    public String getDescription() {
        return description;
    }

    /** @return the pricing policy, or {@code null} before the charge is added to an estimate. */
    public PricingPolicy getPricingPolicy() {
        return pricingPolicy;
    }

    /** @return true once the charge is linked to a pricing policy. */
    public boolean hasPricingPolicy() {
        return pricingPolicy != null;
    }

    /** @return a short line describing the quantities, for printed estimates. */
    public abstract String getDetails();

    @Override
    public String toString() {
        return "#" + chargeNumber + " " + getCategory() + " " + description;
    }
}
