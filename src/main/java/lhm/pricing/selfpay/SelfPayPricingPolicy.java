package lhm.pricing.selfpay;

import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;
import lhm.pricing.ChargeCategory;
import lhm.pricing.PricingPolicy;

/**
 * <b>ConcreteImplementor A</b> of the Bridge pattern: the client pays the charge.
 *
 * <p>When the client pays, the base amount stands (A1 Table 8, step 3). The
 * class is named SelfPay rather than ClientPricingPolicy so that the LHM client
 * is not confused with the "Client" role of the design pattern (A1 section 5.2).</p>
 *
 * <p>The class has no state, so one object could be shared by every charge; a
 * new object per charge is used instead to keep the code simple.</p>
 */
public class SelfPayPricingPolicy implements PricingPolicy {

    /**
     * {@inheritDoc}
     *
     * <p>OCL: {@code pre: baseAmount >= 0 and category->notEmpty()} (PRE17) and
     * {@code post: result = baseAmount} (POST16).</p>
     */
    @Override
    public double applyPricing(double baseAmount, ChargeCategory category) {
        Contract.require(baseAmount >= 0 && category != null, OclConstraint.PRE_APPLY_PRICING);

        double result = baseAmount;

        Contract.ensure(Contract.sameAmount(result, baseAmount), OclConstraint.POST_SELF_PAY_PRICING);
        return result;
    }

    @Override
    public String toString() {
        return "Self-pay (no surcharge)";
    }
}
