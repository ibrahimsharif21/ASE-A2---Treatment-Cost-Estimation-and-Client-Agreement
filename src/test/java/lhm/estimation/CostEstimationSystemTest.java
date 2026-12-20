package lhm.estimation;

import static lhm.TestData.DELTA;
import static lhm.TestData.FIXED_CLOCK;
import static lhm.TestData.TODAY;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.util.List;
import lhm.app.SeedData;
import lhm.charging.ConsultationCharge;
import lhm.charging.MedicineCharge;
import lhm.charging.OperationCharge;
import lhm.charging.TreatmentCharge;
import lhm.ocl.Expect;
import lhm.ocl.OclConstraint;
import lhm.pricing.insurance.InsurancePricingPolicy;
import lhm.pricing.selfpay.SelfPayPricingPolicy;
import org.junit.Before;
import org.junit.Test;

/**
 * Integration tests of the CostEstimation component through its seven system
 * operations, on the seed data. Each operation is tested for its normal
 * behaviour (post-conditions) and for each of its pre-conditions being refused.
 */
public class CostEstimationSystemTest {

    private CostEstimationSystem system;

    @Before
    public void setUp() {
        system = SeedData.createSystem(FIXED_CLOCK);
    }

    // ---------- createEstimate (PRE1, PRE2, POST1) ----------

    @Test
    public void createEstimateLinksANewDraftToTheCourse() {
        String number = system.createEstimate(SeedData.SELF_PAY_COURSE);
        CostEstimate e = system.getEstimate(number);
        assertEquals("EST-0001", number);
        assertSame(e, system.findCourse(SeedData.SELF_PAY_COURSE).getCostEstimate());
        assertEquals(EstimateStatus.DRAFT, e.getStatus());
        assertEquals(1, e.getRevisionNumber());
    }

    @Test
    public void estimateNumbersAreUnique() {
        String first = system.createEstimate(SeedData.SELF_PAY_COURSE);
        String second = system.createEstimate(SeedData.THAMES_INSURED_COURSE);
        assertNotEquals(first, second);
    }

    @Test
    public void createEstimateRefusesUnknownCourse() {
        Expect.precondition(OclConstraint.PRE_COURSE_EXISTS, () -> system.createEstimate("TC-9999"));
        Expect.precondition(OclConstraint.PRE_COURSE_EXISTS, () -> system.createEstimate(null));
    }

    @Test
    public void createEstimateRefusesASecondEstimateForTheSameCourse() {
        system.createEstimate(SeedData.SELF_PAY_COURSE);
        Expect.precondition(OclConstraint.PRE_NO_ESTIMATE_YET, () -> system.createEstimate(SeedData.SELF_PAY_COURSE));
    }

    // ---------- addCharge (PRE3, PRE4, PRE5, POST2, POST3) ----------

    @Test
    public void addChargeGivesSelfPayPricingToAnUninsuredCourse() {
        String number = system.createEstimate(SeedData.SELF_PAY_COURSE);
        TreatmentCharge charge = new MedicineCharge("Tablets", 2.50, 30);
        system.addCharge(number, charge);
        assertEquals(1, charge.getChargeNumber());
        assertSame(SelfPayPricingPolicy.class, charge.getPricingPolicy().getClass());
    }

    @Test
    public void addChargeGivesTheCoursePolicyToAnInsuredCourse() {
        String number = system.createEstimate(SeedData.THAMES_INSURED_COURSE);
        TreatmentCharge charge = new ConsultationCharge("Consultation", 150.00, 2);
        system.addCharge(number, charge);
        InsurancePricingPolicy pricing = (InsurancePricingPolicy) charge.getPricingPolicy();
        assertSame(SeedData.THAMES_POLICY, pricing.getInsurancePolicy());
    }

    @Test
    public void addChargeRefusesUnknownEstimate() {
        Expect.precondition(OclConstraint.PRE_ESTIMATE_EXISTS,
                () -> system.addCharge("EST-0999", new MedicineCharge("Tablets", 1, 1)));
    }

    @Test
    public void addChargeRefusesMissingOrReusedCharge() {
        String first = system.createEstimate(SeedData.SELF_PAY_COURSE);
        String second = system.createEstimate(SeedData.SECOND_SELF_PAY_COURSE);
        TreatmentCharge charge = new MedicineCharge("Tablets", 1, 1);
        system.addCharge(first, charge);
        Expect.precondition(OclConstraint.PRE_NEW_CHARGE, () -> system.addCharge(second, null));
        // Composition: a charge already owned by one estimate cannot join another.
        Expect.precondition(OclConstraint.PRE_NEW_CHARGE, () -> system.addCharge(second, charge));
    }

    // ---------- removeCharge (PRE4, PRE6, POST4) ----------

    @Test
    public void removeChargeRemovesOnlyThatCharge() {
        String number = system.createEstimate(SeedData.SELF_PAY_COURSE);
        system.addCharge(number, new MedicineCharge("A", 1, 1));
        system.addCharge(number, new MedicineCharge("B", 1, 1));
        system.addCharge(number, new MedicineCharge("C", 1, 1));
        system.removeCharge(number, 2);
        List<TreatmentCharge> left = system.getEstimate(number).getCharges();
        assertEquals(2, left.size());
        assertEquals("A", left.get(0).getDescription());
        assertEquals("C", left.get(1).getDescription());
    }

    @Test
    public void removeChargeRefusesUnknownChargeNumber() {
        String number = system.createEstimate(SeedData.SELF_PAY_COURSE);
        system.addCharge(number, new MedicineCharge("A", 1, 1));
        Expect.precondition(OclConstraint.PRE_CHARGE_EXISTS, () -> system.removeCharge(number, 5));
    }

    // ---------- calculateEstimate (PRE4, PRE7, POST5) ----------

    @Test
    public void calculateEstimateForSelfPayIsTheSumOfBaseAmounts() {
        String number = system.createEstimate(SeedData.SELF_PAY_COURSE);
        system.addCharge(number, new ConsultationCharge("Assessment", 120.00, 3));   // 360.00
        system.addCharge(number, new MedicineCharge("Tablets", 2.50, 30));          //  75.00
        assertEquals(435.00, system.calculateEstimate(number), DELTA);
        assertEquals(EstimateStatus.CALCULATED, system.getEstimate(number).getStatus());
    }

    @Test
    public void calculateEstimateForInsuredCourseAddsSurchargesPerCategory() {
        String number = system.createEstimate(SeedData.THAMES_INSURED_COURSE);
        system.addCharge(number, new ConsultationCharge("Consultation", 150.00, 2));     // 300 x 1.10 = 330.00
        system.addCharge(number, new OperationCharge("Arthroscopy", 2500.00, 400.00, 3)); // 3700 x 1.15 = 4255.00
        system.addCharge(number, new MedicineCharge("Vaccine", 45.00, 2));               // 90 x 1.05 = 94.50
        assertEquals(4679.50, system.calculateEstimate(number), DELTA);
    }

    @Test
    public void differentInsurersGiveDifferentTotalsForTheSameItems() {
        String thames = system.createEstimate(SeedData.THAMES_INSURED_COURSE);
        String albion = system.createEstimate(SeedData.ALBION_INSURED_COURSE);
        system.addCharge(thames, new OperationCharge("Surgery", 1800.00, 300.00, 2));
        system.addCharge(albion, new OperationCharge("Surgery", 1800.00, 300.00, 2));
        assertEquals(2760.00, system.calculateEstimate(thames), DELTA);   // 2400 x 1.15
        assertEquals(2880.00, system.calculateEstimate(albion), DELTA);   // 2400 x 1.20
    }

    @Test
    public void calculateEstimateRefusesAnEmptyEstimate() {
        String number = system.createEstimate(SeedData.SELF_PAY_COURSE);
        Expect.precondition(OclConstraint.PRE_HAS_CHARGES, () -> system.calculateEstimate(number));
    }

    @Test
    public void calculatedEstimateCannotBeCalculatedOrChangedAgain() {
        String number = system.createEstimate(SeedData.SELF_PAY_COURSE);
        system.addCharge(number, new MedicineCharge("A", 1, 1));
        system.calculateEstimate(number);
        Expect.precondition(OclConstraint.PRE_ESTIMATE_IS_DRAFT, () -> system.calculateEstimate(number));
        Expect.precondition(OclConstraint.PRE_ESTIMATE_IS_DRAFT,
                () -> system.addCharge(number, new MedicineCharge("B", 1, 1)));
        Expect.precondition(OclConstraint.PRE_ESTIMATE_IS_DRAFT, () -> system.removeCharge(number, 1));
    }

    // ---------- recordClientDecision (PRE8, POST6) ----------

    @Test
    public void agreementAcceptsTheEstimateOnTodaysDate() {
        String number = calculatedSelfPayEstimate();
        double total = system.getEstimate(number).getTotalCost();
        system.recordClientDecision(number, true);
        CostEstimate e = system.getEstimate(number);
        assertEquals(EstimateStatus.ACCEPTED, e.getStatus());
        assertEquals(TODAY, e.getDecisionDate());
        assertEquals(total, e.getTotalCost(), DELTA);            // the agreed cost is unchanged
    }

    @Test
    public void rejectionRejectsTheEstimate() {
        String number = calculatedSelfPayEstimate();
        system.recordClientDecision(number, false);
        assertEquals(EstimateStatus.REJECTED, system.getEstimate(number).getStatus());
        assertEquals(TODAY, system.getEstimate(number).getDecisionDate());
    }

    @Test
    public void decisionIsRefusedBeforeCalculationAndAfterADecision() {
        String number = system.createEstimate(SeedData.SELF_PAY_COURSE);
        Expect.precondition(OclConstraint.PRE_ESTIMATE_IS_CALCULATED, () -> system.recordClientDecision(number, true));
        system.addCharge(number, new MedicineCharge("A", 1, 1));
        system.calculateEstimate(number);
        system.recordClientDecision(number, true);
        Expect.precondition(OclConstraint.PRE_ESTIMATE_IS_CALCULATED, () -> system.recordClientDecision(number, false));
    }

    // ---------- reviseEstimate (PRE9, POST7) ----------

    @Test
    public void revisionReopensARejectedEstimateAndKeepsItsCharges() {
        String number = calculatedSelfPayEstimate();
        system.recordClientDecision(number, false);
        system.reviseEstimate(number);
        CostEstimate e = system.getEstimate(number);
        assertEquals(EstimateStatus.DRAFT, e.getStatus());
        assertEquals(2, e.getRevisionNumber());
        assertEquals(0.0, e.getTotalCost(), DELTA);
        assertEquals(2, e.getCharges().size());
    }

    @Test
    public void onlyARejectedEstimateCanBeRevised() {
        String number = calculatedSelfPayEstimate();
        Expect.precondition(OclConstraint.PRE_ESTIMATE_IS_REJECTED, () -> system.reviseEstimate(number));
        system.recordClientDecision(number, true);
        Expect.precondition(OclConstraint.PRE_ESTIMATE_IS_REJECTED, () -> system.reviseEstimate(number));
    }

    // ---------- getEstimate (PRE3, POST8) ----------

    @Test
    public void getEstimateRefusesUnknownNumber() {
        Expect.precondition(OclConstraint.PRE_ESTIMATE_EXISTS, () -> system.getEstimate("EST-0999"));
        Expect.precondition(OclConstraint.PRE_ESTIMATE_EXISTS, () -> system.getEstimate(null));
    }

    // ---------- set-up and invariants ----------

    @Test(expected = IllegalArgumentException.class)
    public void duplicateCourseNumberIsRefused() {
        system.addTreatmentCourse(system.findCourse(SeedData.SELF_PAY_COURSE));
    }

    @Test
    public void seededSystemSatisfiesAllInvariants() {
        assertEquals(4, system.getCourses().size());
        assertTrue(system.checkAllInvariants().isEmpty());
    }

    @Test
    public void pricingCannotBeRewiredOnceTheChargeIsInAnEstimate() {
        String number = system.createEstimate(SeedData.THAMES_INSURED_COURSE);
        TreatmentCharge charge = new ConsultationCharge("Consultation", 150.00, 1);
        system.addCharge(number, charge);
        Expect.precondition(OclConstraint.PRE_SET_PRICING_POLICY,
                () -> charge.setPricingPolicy(new SelfPayPricingPolicy()));
        assertTrue(system.checkAllInvariants().isEmpty());
    }

    @Test
    public void invariantCheckerDetectsAChargePricedForTheWrongPayer() throws Exception {
        String number = system.createEstimate(SeedData.THAMES_INSURED_COURSE);
        TreatmentCharge charge = new ConsultationCharge("Consultation", 150.00, 1);
        system.addCharge(number, charge);
        assertTrue(system.checkAllInvariants().isEmpty());

        // The public API can no longer break INV12 (see the test above), so the fault is
        // injected directly into the private field with reflection, simulating corrupted state.
        Field pricing = TreatmentCharge.class.getDeclaredField("pricingPolicy");
        pricing.setAccessible(true);
        pricing.set(charge, new SelfPayPricingPolicy());

        List<String> violations = system.checkAllInvariants();
        assertEquals(1, violations.size());
        assertTrue(violations.get(0).contains(OclConstraint.INV_PRICING_MATCHES_PAYER.getId()));
        assertFalse(violations.get(0).isEmpty());
    }

    private String calculatedSelfPayEstimate() {
        String number = system.createEstimate(SeedData.SELF_PAY_COURSE);
        system.addCharge(number, new ConsultationCharge("Assessment", 120.00, 3));
        system.addCharge(number, new MedicineCharge("Tablets", 2.50, 30));
        system.calculateEstimate(number);
        return number;
    }
}
