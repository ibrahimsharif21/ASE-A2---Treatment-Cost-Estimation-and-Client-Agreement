package lhm.charging;

import static lhm.TestData.DELTA;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import lhm.ocl.Expect;
import lhm.ocl.OclConstraint;
import lhm.pricing.ChargeCategory;
import lhm.pricing.PricingPolicy;
import lhm.pricing.insurance.InsurancePolicy;
import lhm.pricing.insurance.InsurancePricingPolicy;
import lhm.pricing.selfpay.SelfPayPricingPolicy;
import org.junit.Test;

/**
 * Unit tests for the Abstraction side of the Bridge: TreatmentCharge and its
 * three refined abstractions. They cover the base-amount formulas (POST19),
 * the attribute invariants with their boundary values (INV13 to INV16), and the
 * behaviour of the bridge itself (PRE15, PRE16, POST15).
 */
public class TreatmentChargeTest {

    private final InsurancePolicy policy = new InsurancePolicy("POL-1", "Test Insurer", 0.10, 0.15, 0.05);

    // ---------- base amounts and polymorphism (POST19) ----------

    @Test
    public void consultationBaseIsSessionFeeTimesSessions() {
        assertEquals(360.00, new ConsultationCharge("Assessment", 120.00, 3).getBaseAmount(), DELTA);
    }

    @Test
    public void operationBaseIsProcedureFeePlusPractitionerFees() {
        assertEquals(3700.00, new OperationCharge("Arthroscopy", 2500.00, 400.00, 3).getBaseAmount(), DELTA);
    }

    @Test
    public void medicineBaseIsUnitPriceTimesQuantity() {
        assertEquals(75.00, new MedicineCharge("Tablets", 2.50, 30).getBaseAmount(), DELTA);
    }

    @Test
    public void eachSubclassReportsItsOwnCategory() {
        assertEquals(ChargeCategory.CONSULTATION, new ConsultationCharge("A", 1, 1).getCategory());
        assertEquals(ChargeCategory.OPERATION, new OperationCharge("B", 1, 1, 1).getCategory());
        assertEquals(ChargeCategory.MEDICINE, new MedicineCharge("C", 1, 1).getCategory());
    }

    @Test
    public void sameMessageGivesEachKindItsOwnAmount() {
        // Polymorphism: one loop, one message, three different calculations.
        TreatmentCharge[] charges = {
            new ConsultationCharge("A", 100.00, 2), new OperationCharge("B", 1000.00, 100.00, 2),
            new MedicineCharge("C", 5.00, 4)
        };
        double[] expected = {200.00, 1200.00, 20.00};
        for (int i = 0; i < charges.length; i++) {
            charges[i].setPricingPolicy(new SelfPayPricingPolicy());
            assertEquals(expected[i], charges[i].calculateAmount(), DELTA);
        }
    }

    // ---------- boundaries of the attribute invariants ----------

    @Test
    public void smallestValidValuesAreAccepted() {
        // Lower boundaries: fee 0 and quantity 1 are valid.
        assertEquals(0.0, new ConsultationCharge("Free check-up", 0.0, 1).getBaseAmount(), DELTA);
        assertEquals(0.0, new OperationCharge("Waived", 0.0, 0.0, 1).getBaseAmount(), DELTA);
        assertEquals(0.0, new MedicineCharge("Sample", 0.0, 1).getBaseAmount(), DELTA);
    }

    @Test
    public void zeroQuantitiesAreRejected() {
        // Just below the boundary: 0 sessions, 0 practitioners, 0 units (scenario step 3.1).
        Expect.invariant(OclConstraint.INV_CONSULTATION_VALUES, () -> new ConsultationCharge("A", 120.00, 0));
        Expect.invariant(OclConstraint.INV_OPERATION_VALUES, () -> new OperationCharge("B", 2500.00, 400.00, 0));
        Expect.invariant(OclConstraint.INV_MEDICINE_VALUES, () -> new MedicineCharge("C", 2.50, 0));
    }

    @Test
    public void negativeFeesAreRejected() {
        Expect.invariant(OclConstraint.INV_CONSULTATION_VALUES, () -> new ConsultationCharge("A", -0.01, 1));
        Expect.invariant(OclConstraint.INV_OPERATION_VALUES, () -> new OperationCharge("B", -1, 0, 1));
        Expect.invariant(OclConstraint.INV_OPERATION_VALUES, () -> new OperationCharge("B", 0, -1, 1));
        Expect.invariant(OclConstraint.INV_MEDICINE_VALUES, () -> new MedicineCharge("C", -2.50, 1));
    }

    @Test
    public void blankOrMissingDescriptionIsRejected() {
        Expect.invariant(OclConstraint.INV_CHARGE_DESCRIPTION, () -> new MedicineCharge("   ", 1, 1));
        Expect.invariant(OclConstraint.INV_CHARGE_DESCRIPTION, () -> new MedicineCharge(null, 1, 1));
    }

    // ---------- the bridge (PRE15, PRE16, POST15) ----------

    @Test
    public void chargeCannotBePricedWithoutAPolicy() {
        TreatmentCharge charge = new MedicineCharge("Tablets", 2.50, 30);
        assertFalse(charge.hasPricingPolicy());
        Expect.precondition(OclConstraint.PRE_PRICING_POLICY_SET, charge::calculateAmount);
    }

    @Test
    public void pricingPolicyCannotBeNull() {
        Expect.precondition(OclConstraint.PRE_SET_PRICING_POLICY,
                () -> new MedicineCharge("Tablets", 2.50, 30).setPricingPolicy(null));
    }

    @Test
    public void pricingPolicyIsFixedOnceTheChargeIsNumbered() {
        TreatmentCharge charge = new MedicineCharge("Tablets", 2.50, 30);
        charge.setPricingPolicy(new SelfPayPricingPolicy());
        charge.assignChargeNumber(1);                   // the charge now belongs to an estimate
        Expect.precondition(OclConstraint.PRE_SET_PRICING_POLICY,
                () -> charge.setPricingPolicy(new InsurancePricingPolicy(policy)));
    }

    @Test
    public void swappingTheImplementorChangesTheAmountButNotTheCharge() {
        TreatmentCharge operation = new OperationCharge("Arthroscopy", 2500.00, 400.00, 3);

        operation.setPricingPolicy(new SelfPayPricingPolicy());
        assertEquals(3700.00, operation.calculateAmount(), DELTA);

        operation.setPricingPolicy(new InsurancePricingPolicy(policy));
        assertEquals(4255.00, operation.calculateAmount(), DELTA);   // 3700 x 1.15
        assertTrue(operation.hasPricingPolicy());
    }

    @Test
    public void aNewPricingArrangementNeedsNoChangeToChargeClasses() {
        // Maintainability check of the Bridge: a scheme that adds a flat GBP 25 admin fee is
        // added here as a new implementor, without editing any charge class.
        PricingPolicy flatFee = (base, category) -> base + 25.00;   // a new ConcreteImplementor
        TreatmentCharge consultation = new ConsultationCharge("Review", 100.00, 1);
        consultation.setPricingPolicy(flatFee);
        assertEquals(125.00, consultation.calculateAmount(), DELTA);
    }

    // ---------- charge numbering (composition) ----------

    @Test
    public void newChargeHasNoNumberUntilItJoinsAnEstimate() {
        assertEquals(0, new MedicineCharge("Tablets", 1, 1).getChargeNumber());
    }

    @Test(expected = IllegalStateException.class)
    public void chargeNumberCanBeAssignedOnlyOnce() {
        TreatmentCharge charge = new MedicineCharge("Tablets", 1, 1);
        charge.assignChargeNumber(1);
        charge.assignChargeNumber(2);
    }

    @Test(expected = IllegalArgumentException.class)
    public void chargeNumbersStartAtOne() {
        new MedicineCharge("Tablets", 1, 1).assignChargeNumber(0);
    }
}
