package lhm.app;

import static lhm.TestData.DELTA;
import static lhm.TestData.FIXED_CLOCK;
import static lhm.TestData.TODAY;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import lhm.charging.ConsultationCharge;
import lhm.charging.MedicineCharge;
import lhm.charging.OperationCharge;
import lhm.estimation.CostEstimate;
import lhm.estimation.CostEstimationInterface;
import lhm.estimation.CostEstimationSystem;
import lhm.estimation.EstimateStatus;
import org.junit.Before;
import org.junit.Test;

/**
 * System-level (black-box) tests: each test follows a complete path through the
 * A1 use case Estimate Treatment Cost, using only the component's provides
 * interface, exactly as a user interface would. The expected totals were worked
 * out by hand from the seed prices and rates (see docs/Testing.md).
 */
public class UseCaseScenarioTest {

    private CostEstimationSystem system;
    private CostEstimationInterface costEstimation;

    @Before
    public void setUp() {
        system = SeedData.createSystem(FIXED_CLOCK);
        costEstimation = system;
    }

    /** Happy-day scenario, steps 1 to 11, for a self-paying client. */
    @Test
    public void happyDayScenarioSelfPay() {
        String number = costEstimation.createEstimate(SeedData.SELF_PAY_COURSE);           // steps 1-2
        costEstimation.addCharge(number, new ConsultationCharge("Physiotherapy assessment", 120.00, 3)); // 3-4
        costEstimation.addCharge(number, new MedicineCharge("Anti-inflammatory tablets", 2.50, 30));
        double total = costEstimation.calculateEstimate(number);                          // steps 5-7
        costEstimation.recordClientDecision(number, true);                                // steps 9-11

        CostEstimate estimate = costEstimation.getEstimate(number);
        assertEquals(435.00, total, DELTA);
        assertEquals(EstimateStatus.ACCEPTED, estimate.getStatus());
        assertEquals(TODAY, estimate.getDecisionDate());
        assertTrue(system.checkAllInvariants().isEmpty());
    }

    /** Alternate step 9.1 followed by the extending use case Revise Cost Estimate. */
    @Test
    public void rejectedEstimateIsRevisedAndThenAccepted() {
        String number = costEstimation.createEstimate(SeedData.THAMES_INSURED_COURSE);
        costEstimation.addCharge(number, new ConsultationCharge("Orthopaedic consultation", 150.00, 2));
        costEstimation.addCharge(number, new OperationCharge("Knee arthroscopy", 2500.00, 400.00, 3));
        costEstimation.addCharge(number, new MedicineCharge("Tetanus vaccine", 45.00, 2));
        assertEquals(4679.50, costEstimation.calculateEstimate(number), DELTA);

        costEstimation.recordClientDecision(number, false);                 // client rejects
        costEstimation.reviseEstimate(number);                              // <<extend>> Revise Cost Estimate
        costEstimation.removeCharge(number, 2);
        costEstimation.addCharge(number, new OperationCharge("Knee arthroscopy (reduced team)", 2500.00, 400.00, 2));
        assertEquals(4219.50, costEstimation.calculateEstimate(number), DELTA);  // 330 + 94.50 + 3795
        costEstimation.recordClientDecision(number, true);

        CostEstimate estimate = costEstimation.getEstimate(number);
        assertEquals(EstimateStatus.ACCEPTED, estimate.getStatus());
        assertEquals(2, estimate.getRevisionNumber());
        assertEquals(3, estimate.getCharges().size());
        assertTrue(system.checkAllInvariants().isEmpty());
    }

    /** All four seed courses can be estimated independently. */
    @Test
    public void everySeedCourseCanBeEstimated() {
        String[] courses = {SeedData.SELF_PAY_COURSE, SeedData.THAMES_INSURED_COURSE,
            SeedData.ALBION_INSURED_COURSE, SeedData.SECOND_SELF_PAY_COURSE};
        double[] expected = {100.00, 110.00, 108.00, 100.00};   // one 100.00 consultation each
        for (int i = 0; i < courses.length; i++) {
            String number = costEstimation.createEstimate(courses[i]);
            costEstimation.addCharge(number, new ConsultationCharge("Check-up", 100.00, 1));
            assertEquals(courses[i], expected[i], costEstimation.calculateEstimate(number), DELTA);
        }
        assertTrue(system.checkAllInvariants().isEmpty());
    }
}
