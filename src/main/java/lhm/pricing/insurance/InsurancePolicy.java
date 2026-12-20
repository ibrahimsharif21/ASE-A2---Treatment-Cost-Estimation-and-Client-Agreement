package lhm.pricing.insurance;

import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;
import lhm.pricing.ChargeCategory;

/**
 * An insurance policy provided by an insurer, holding the surcharge rates that
 * the policy adds for each type of treatment.
 *
 * <p>Case study: "Insurance policies may have additional surcharges and costing
 * depending on treatment types and medicines." A rate is a fraction: 0.10 means
 * a 10% surcharge. The rates are example data (A1 assumption A5).</p>
 *
 * <p>Different insurers are data, not classes: each insurer's terms are held in
 * an InsurancePolicy object, so a new insurer needs no new code
 * (A1 section 5.3).</p>
 *
 * <p>The class is immutable (all fields final, no setters). This protects
 * invariant INV8: a calculated total cannot silently become wrong because a
 * rate changed afterwards.</p>
 */
public final class InsurancePolicy {

    private final String policyNumber;
    private final String insurerName;
    private final double consultationSurcharge;
    private final double operationSurcharge;
    private final double medicineSurcharge;

    /**
     * Creates a policy. The arguments must satisfy invariant INV17 (validPolicy),
     * otherwise the object is not created.
     *
     * @throws lhm.ocl.InvariantViolationException if a number or name is blank or a rate is negative
     */
    public InsurancePolicy(String policyNumber, String insurerName, double consultationSurcharge,
                           double operationSurcharge, double medicineSurcharge) {
        Contract.invariant(Contract.hasText(policyNumber) && Contract.hasText(insurerName)
                        && consultationSurcharge >= 0 && operationSurcharge >= 0 && medicineSurcharge >= 0,
                OclConstraint.INV_INSURANCE_POLICY_VALUES);
        this.policyNumber = policyNumber;
        this.insurerName = insurerName;
        this.consultationSurcharge = consultationSurcharge;
        this.operationSurcharge = operationSurcharge;
        this.medicineSurcharge = medicineSurcharge;
    }

    /**
     * Returns the surcharge rate this policy sets for a type of treatment.
     *
     * <p>OCL POST18 (rateForCategory): the result is the rate of the matching
     * category. This post-condition simply restates the switch below, so it is
     * verified by unit tests rather than checked again at run time.</p>
     *
     * @param category the kind of charge
     * @return the rate as a fraction, for example 0.15 for 15%
     */
    public double getSurchargeRate(ChargeCategory category) {
        if (category == null) {
            throw new IllegalArgumentException("A charge category is required");
        }
        switch (category) {
            case CONSULTATION:
                return consultationSurcharge;
            case OPERATION:
                return operationSurcharge;
            case MEDICINE:
                return medicineSurcharge;
            default:
                // Unreachable while ChargeCategory has three values; protects against a new
                // category being added without a rate.
                throw new IllegalStateException("No surcharge rate for " + category);
        }
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public String getInsurerName() {
        return insurerName;
    }

    @Override
    public String toString() {
        return insurerName + " policy " + policyNumber;
    }
}
