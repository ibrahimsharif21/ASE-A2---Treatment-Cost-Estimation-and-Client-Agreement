package lhm.pricing.insurance;

import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;
import lhm.pricing.ChargeCategory;
import lhm.pricing.PricingPolicy;

/**
 * <b>ConcreteImplementor B</b> of the Bridge pattern: an insurance policy pays
 * and adds the surcharge it sets for the type of treatment.
 *
 * <p>It "uses the rates of" exactly one {@link InsurancePolicy} (multiplicity 1,
 * invariant INV18). The charge passes its category as data, and this class looks
 * up the rate, so no class has to test the type of another (A1 section 5.3).</p>
 */
public class InsurancePricingPolicy implements PricingPolicy {

    private final InsurancePolicy insurancePolicy;

    /**
     * @param insurancePolicy the policy whose rates are used; required (INV18)
     * @throws lhm.ocl.InvariantViolationException if {@code insurancePolicy} is null
     */
    public InsurancePricingPolicy(InsurancePolicy insurancePolicy) {
        Contract.invariant(insurancePolicy != null, OclConstraint.INV_INSURANCE_PRICING_HAS_POLICY);
        this.insurancePolicy = insurancePolicy;
    }

    /**
     * {@inheritDoc}
     *
     * <p>OCL PRE17: {@code baseAmount >= 0 and category->notEmpty()}.<br>
     * OCL POST17: {@code result = baseAmount * (1 + self.insurancePolicy.getSurchargeRate(category))}.
     * The post-condition is checked in its weaker, independent form
     * {@code result >= baseAmount}; the exact formula is verified by unit tests.</p>
     */
    @Override
    public double applyPricing(double baseAmount, ChargeCategory category) {
        Contract.require(baseAmount >= 0 && category != null, OclConstraint.PRE_APPLY_PRICING);

        double rate = insurancePolicy.getSurchargeRate(category);
        double result = baseAmount * (1 + rate);

        Contract.ensure(result >= baseAmount - Contract.TOLERANCE, OclConstraint.POST_INSURANCE_PRICING);
        return result;
    }

    /** @return the policy whose rates this pricing uses (navigation {@code insurancePolicy} in INV12). */
    public InsurancePolicy getInsurancePolicy() {
        return insurancePolicy;
    }

    @Override
    public String toString() {
        return "Insurance: " + insurancePolicy;
    }
}
