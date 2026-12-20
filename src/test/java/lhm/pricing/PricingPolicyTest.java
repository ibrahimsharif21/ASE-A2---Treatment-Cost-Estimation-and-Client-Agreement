package lhm.pricing;

import static lhm.TestData.DELTA;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;

import lhm.ocl.Expect;
import lhm.ocl.OclConstraint;
import lhm.pricing.insurance.InsurancePolicy;
import lhm.pricing.insurance.InsurancePricingPolicy;
import lhm.pricing.selfpay.SelfPayPricingPolicy;
import org.junit.Test;

/**
 * Unit tests for the Implementor side of the Bridge: the two pricing policies
 * and the insurance policy that holds the surcharge rates.
 *
 * <p>These classes have no dependency on charges or estimates, so they are
 * tested in complete isolation, as A1 section 6.4 anticipated
 * ("the pricing components can be unit tested without any estimate").</p>
 */
public class PricingPolicyTest {

    private final InsurancePolicy policy = new InsurancePolicy("POL-1", "Test Insurer", 0.10, 0.15, 0.05);

    // ---------- SelfPayPricingPolicy (POST16: result = baseAmount) ----------

    @Test
    public void selfPayReturnsBaseAmountUnchanged() {
        PricingPolicy selfPay = new SelfPayPricingPolicy();
        for (ChargeCategory category : ChargeCategory.values()) {
            assertEquals(250.00, selfPay.applyPricing(250.00, category), DELTA);
        }
    }

    @Test
    public void selfPayAcceptsZeroBaseAmountBoundary() {
        assertEquals(0.0, new SelfPayPricingPolicy().applyPricing(0.0, ChargeCategory.MEDICINE), DELTA);
    }

    @Test
    public void selfPayRejectsNegativeBaseAmount() {
        Expect.precondition(OclConstraint.PRE_APPLY_PRICING,
                () -> new SelfPayPricingPolicy().applyPricing(-0.01, ChargeCategory.MEDICINE));
    }

    @Test
    public void selfPayRejectsMissingCategory() {
        Expect.precondition(OclConstraint.PRE_APPLY_PRICING,
                () -> new SelfPayPricingPolicy().applyPricing(10.0, null));
    }

    // ---------- InsurancePricingPolicy (POST17: base * (1 + rate)) ----------

    @Test
    public void insuranceAddsTheSurchargeForEachCategory() {
        PricingPolicy insurance = new InsurancePricingPolicy(policy);
        assertEquals(110.00, insurance.applyPricing(100.00, ChargeCategory.CONSULTATION), DELTA);
        assertEquals(4255.00, insurance.applyPricing(3700.00, ChargeCategory.OPERATION), DELTA);
        assertEquals(94.50, insurance.applyPricing(90.00, ChargeCategory.MEDICINE), DELTA);
    }

    @Test
    public void insuranceWithZeroRateBehavesLikeSelfPayBoundary() {
        InsurancePolicy noSurcharge = new InsurancePolicy("POL-0", "Zero Insurer", 0, 0, 0);
        assertEquals(500.00, new InsurancePricingPolicy(noSurcharge).applyPricing(500.00, ChargeCategory.OPERATION),
                DELTA);
    }

    @Test
    public void insuranceRejectsNegativeBaseAmount() {
        Expect.precondition(OclConstraint.PRE_APPLY_PRICING,
                () -> new InsurancePricingPolicy(policy).applyPricing(-1.0, ChargeCategory.CONSULTATION));
    }

    @Test
    public void insurancePricingNeedsAPolicy() {
        Expect.invariant(OclConstraint.INV_INSURANCE_PRICING_HAS_POLICY, () -> new InsurancePricingPolicy(null));
    }

    @Test
    public void insurancePricingNavigatesToItsPolicy() {
        assertSame(policy, new InsurancePricingPolicy(policy).getInsurancePolicy());
    }

    // ---------- InsurancePolicy (INV17, POST18) ----------

    @Test
    public void surchargeRateDependsOnTreatmentType() {
        assertEquals(0.10, policy.getSurchargeRate(ChargeCategory.CONSULTATION), DELTA);
        assertEquals(0.15, policy.getSurchargeRate(ChargeCategory.OPERATION), DELTA);
        assertEquals(0.05, policy.getSurchargeRate(ChargeCategory.MEDICINE), DELTA);
    }

    @Test
    public void policyRejectsNegativeSurcharge() {
        Expect.invariant(OclConstraint.INV_INSURANCE_POLICY_VALUES,
                () -> new InsurancePolicy("POL-2", "Insurer", 0.10, -0.01, 0.05));
    }

    @Test
    public void policyRejectsBlankPolicyNumberOrInsurer() {
        Expect.invariant(OclConstraint.INV_INSURANCE_POLICY_VALUES, () -> new InsurancePolicy(" ", "Insurer", 0, 0, 0));
        Expect.invariant(OclConstraint.INV_INSURANCE_POLICY_VALUES, () -> new InsurancePolicy("POL-3", null, 0, 0, 0));
    }

    @Test(expected = IllegalArgumentException.class)
    public void surchargeRateNeedsACategory() {
        policy.getSurchargeRate(null);
    }
}
