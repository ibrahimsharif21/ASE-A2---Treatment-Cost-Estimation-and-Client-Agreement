package lhm.estimation;

import static lhm.TestData.DELTA;
import static lhm.TestData.TODAY;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.time.LocalDate;
import lhm.charging.ConsultationCharge;
import lhm.charging.MedicineCharge;
import lhm.charging.TreatmentCharge;
import lhm.ocl.Expect;
import lhm.ocl.OclConstraint;
import lhm.pricing.selfpay.SelfPayPricingPolicy;
import org.junit.Before;
import org.junit.Test;

/**
 * Unit tests for CostEstimate on its own: its state machine
 * (DRAFT -> CALCULATED -> ACCEPTED / REJECTED -> DRAFT), its composition of
 * charges and its class invariants. The test is in the same package as
 * CostEstimate, so it can use the package-private constructor directly instead
 * of going through the system class (a white-box unit test).
 */
public class CostEstimateTest {

    private CostEstimate estimate;

    @Before
    public void setUp() {
        TreatmentCourse course = new TreatmentCourse("TC-T1", LocalDate.of(2026, 12, 1),
                new Client("C-T1", "Test Client"), new Practitioner("P-T1", "Dr Test"), null);
        estimate = new CostEstimate("EST-T1", course);
        course.attachEstimate(estimate);
    }

    private static TreatmentCharge selfPay(TreatmentCharge charge) {
        charge.setPricingPolicy(new SelfPayPricingPolicy());
        return charge;
    }

    @Test
    public void newEstimateIsAnEmptyDraftAtRevisionOne() {
        assertEquals(EstimateStatus.DRAFT, estimate.getStatus());
        assertEquals(1, estimate.getRevisionNumber());
        assertEquals(0.0, estimate.getTotalCost(), DELTA);
        assertTrue(estimate.getCharges().isEmpty());
        assertNull(estimate.getDecisionDate());
    }

    @Test
    public void chargesAreNumberedInOrderAndNumbersAreNotReused() {
        estimate.addCharge(selfPay(new MedicineCharge("A", 1, 1)));
        estimate.addCharge(selfPay(new MedicineCharge("B", 1, 1)));
        estimate.removeCharge(2);
        TreatmentCharge third = selfPay(new MedicineCharge("C", 1, 1));
        estimate.addCharge(third);
        assertEquals(3, third.getChargeNumber());        // not 2 again
        assertEquals(2, estimate.getCharges().size());
    }

    @Test
    public void totalIsTheSumOfTheChargeAmounts() {
        estimate.addCharge(selfPay(new ConsultationCharge("Assessment", 120.00, 3)));
        estimate.addCharge(selfPay(new MedicineCharge("Tablets", 2.50, 30)));
        assertEquals(435.00, estimate.calculateTotal(), DELTA);
        assertEquals(EstimateStatus.CALCULATED, estimate.getStatus());
    }

    @Test
    public void singleChargeIsTheSmallestCalculableEstimate() {
        estimate.addCharge(selfPay(new MedicineCharge("Tablets", 2.50, 1)));
        assertEquals(2.50, estimate.calculateTotal(), DELTA);
    }

    @Test
    public void emptyEstimateCannotBeCalculated() {
        Expect.precondition(OclConstraint.PRE_CALCULATE_TOTAL, estimate::calculateTotal);
    }

    @Test
    public void chargeWithoutPricingPolicyIsRefused() {
        Expect.precondition(OclConstraint.PRE_ADD_TO_DRAFT, () -> estimate.addCharge(new MedicineCharge("A", 1, 1)));
    }

    @Test
    public void unknownChargeCannotBeRemoved() {
        Expect.precondition(OclConstraint.PRE_REMOVE_FROM_DRAFT, () -> estimate.removeCharge(7));
    }

    @Test
    public void acceptRecordsStatusAndDate() {
        estimate.addCharge(selfPay(new MedicineCharge("A", 1, 1)));
        estimate.calculateTotal();
        estimate.accept(TODAY);
        assertEquals(EstimateStatus.ACCEPTED, estimate.getStatus());
        assertEquals(TODAY, estimate.getDecisionDate());
    }

    @Test
    public void decisionNeedsACalculatedEstimateAndADate() {
        Expect.precondition(OclConstraint.PRE_DECIDE, () -> estimate.accept(TODAY));   // still DRAFT
        estimate.addCharge(selfPay(new MedicineCharge("A", 1, 1)));
        estimate.calculateTotal();
        Expect.precondition(OclConstraint.PRE_DECIDE, () -> estimate.reject(null));
    }

    @Test
    public void reopenMakesARejectedEstimateTheNextRevision() {
        estimate.addCharge(selfPay(new MedicineCharge("A", 4, 1)));
        estimate.calculateTotal();
        estimate.reject(TODAY);
        estimate.reopen();
        assertEquals(EstimateStatus.DRAFT, estimate.getStatus());
        assertEquals(2, estimate.getRevisionNumber());
        assertEquals(0.0, estimate.getTotalCost(), DELTA);
        assertNull(estimate.getDecisionDate());
        assertEquals(1, estimate.getCharges().size());   // charges kept
    }

    @Test
    public void onlyARejectedEstimateCanBeReopened() {
        Expect.precondition(OclConstraint.PRE_REOPEN, estimate::reopen);
    }

    @Test
    public void acceptedEstimateCannotBeChanged() {
        estimate.addCharge(selfPay(new MedicineCharge("A", 1, 1)));
        estimate.calculateTotal();
        estimate.accept(TODAY);
        Expect.precondition(OclConstraint.PRE_ADD_TO_DRAFT, () -> estimate.addCharge(selfPay(new MedicineCharge("B", 1, 1))));
        Expect.precondition(OclConstraint.PRE_REMOVE_FROM_DRAFT, () -> estimate.removeCharge(1));
        Expect.precondition(OclConstraint.PRE_REOPEN, estimate::reopen);
    }

    @Test(expected = UnsupportedOperationException.class)
    public void chargeListCannotBeChangedFromOutside() {
        estimate.getCharges().add(selfPay(new MedicineCharge("Sneaky", 1, 1)));   // encapsulation
    }

    @Test
    public void invariantsHoldAfterEveryStep() {
        estimate.checkInvariants();
        estimate.addCharge(selfPay(new MedicineCharge("A", 1, 1)));
        estimate.checkInvariants();
        estimate.calculateTotal();
        estimate.checkInvariants();
        estimate.reject(TODAY);
        estimate.checkInvariants();
        estimate.reopen();
        estimate.checkInvariants();
    }
}
