package lhm.estimation;

import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import lhm.charging.TreatmentCharge;
import lhm.ocl.Contract;
import lhm.ocl.InvariantViolationException;
import lhm.ocl.OclConstraint;
import lhm.pricing.PricingPolicy;
import lhm.pricing.insurance.InsurancePricingPolicy;
import lhm.pricing.selfpay.SelfPayPricingPolicy;

/**
 * The system class of the use case Estimate Treatment Cost (A1 section 3.4)
 * and the implementation class of the CostEstimation component (A1 Figure 5).
 *
 * <p>It is the only class a user interface needs to call. It calculates
 * nothing itself: it finds the right objects, checks the pre-conditions and
 * passes messages on to them (message passing, A1 section 3.5). It also plays
 * the part that A1 gives to the EstimateManagement component: it selects the
 * pricing policy for a course and gives it to each charge (A1 section 6.3),
 * so it is the only place that names the concrete pricing classes.</p>
 *
 * <p>"manages" (1 to 0..* TreatmentCourse) is a map from course number to
 * course. The map key keeps course numbers unique (INV4).</p>
 *
 * <p>A {@link Clock} is injected so that the decision date can be fixed in unit
 * tests; the no-argument constructor uses the computer's clock.</p>
 */
public class CostEstimationSystem implements CostEstimationInterface {

    private final Map<String, TreatmentCourse> courses = new LinkedHashMap<>();
    private final Clock clock;
    private int lastEstimateNumber;

    /** Creates an empty system that uses the computer's clock and time zone. */
    public CostEstimationSystem() {
        this(Clock.systemDefaultZone());
    }

    /** @param clock the clock used to date the client's decision */
    public CostEstimationSystem(Clock clock) {
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    // ------------------------------------------------------------------
    // Set-up (outside the use case)
    // ------------------------------------------------------------------

    /**
     * Registers a treatment course with the system. Appointments and course
     * creation are outside this use case (A1 Table 1), so this method is not
     * part of {@link CostEstimationInterface}; it is how the seed data and the
     * tests load the courses that, in the full LHM system, would come from the
     * treatment records (the requires interface in A1 Figure 6b).
     *
     * @throws IllegalArgumentException if a course with the same number exists (INV4)
     */
    public void addTreatmentCourse(TreatmentCourse course) {
        Objects.requireNonNull(course, "course");
        if (courses.containsKey(course.getCourseNumber())) {
            throw new IllegalArgumentException("Course " + course.getCourseNumber() + " is already registered");
        }
        courses.put(course.getCourseNumber(), course);
    }

    /** @return the course with that number, or {@code null}. */
    public TreatmentCourse findCourse(String courseNumber) {
        return courseNumber == null ? null : courses.get(courseNumber);
    }

    /** @return all managed courses, read-only. */
    public Collection<TreatmentCourse> getCourses() {
        return Collections.unmodifiableCollection(courses.values());
    }

    // ------------------------------------------------------------------
    // System operations (CostEstimationInterface)
    // ------------------------------------------------------------------

    @Override
    public String createEstimate(String courseNumber) {
        TreatmentCourse course = findCourse(courseNumber);
        Contract.require(course != null, OclConstraint.PRE_COURSE_EXISTS);
        Contract.require(course.getCostEstimate() == null, OclConstraint.PRE_NO_ESTIMATE_YET);

        String estimateNumber = nextEstimateNumber();
        CostEstimate estimate = new CostEstimate(estimateNumber, course);   // the <<create>> message
        course.attachEstimate(estimate);

        // POST1 newDraftEstimate
        CostEstimate e = estimate(estimateNumber);
        Contract.ensure(e != null && e.getCourse() == course && e.getStatus() == EstimateStatus.DRAFT
                && e.getRevisionNumber() == 1 && e.getTotalCost() == 0 && e.getCharges().isEmpty(),
                OclConstraint.POST_NEW_DRAFT_ESTIMATE);
        return estimateNumber;
    }

    @Override
    public void addCharge(String estimateNumber, TreatmentCharge charge) {
        CostEstimate e = requireEstimate(estimateNumber);
        Contract.require(e.getStatus() == EstimateStatus.DRAFT, OclConstraint.PRE_ESTIMATE_IS_DRAFT);
        Contract.require(charge != null && charge.getChargeNumber() == 0, OclConstraint.PRE_NEW_CHARGE);
        List<TreatmentCharge> chargesAtPre = new ArrayList<>(e.getCharges());   // e.charges@pre

        // The Bridge is wired here: the abstraction (charge) gets its implementor (pricing policy).
        charge.setPricingPolicy(selectPricingPolicy(e.getCourse()));
        e.addCharge(charge);

        // POST2 chargeAdded: charges = charges@pre->including(charge), and the new number is the highest
        List<TreatmentCharge> expected = new ArrayList<>(chargesAtPre);
        expected.add(charge);
        Contract.ensure(e.getCharges().equals(expected)
                        && chargesAtPre.stream().allMatch(c -> c.getChargeNumber() < charge.getChargeNumber()),
                OclConstraint.POST_CHARGE_ADDED);
        // POST3 pricingForPayer (oclIsTypeOf becomes getClass() ==)
        Class<?> expectedPricing = e.getCourse().isInsured() ? InsurancePricingPolicy.class : SelfPayPricingPolicy.class;
        Contract.ensure(charge.getPricingPolicy().getClass() == expectedPricing, OclConstraint.POST_PRICING_FOR_PAYER);
    }

    @Override
    public void removeCharge(String estimateNumber, int chargeNumber) {
        CostEstimate e = requireEstimate(estimateNumber);
        Contract.require(e.getStatus() == EstimateStatus.DRAFT, OclConstraint.PRE_ESTIMATE_IS_DRAFT);
        Contract.require(e.findCharge(chargeNumber) != null, OclConstraint.PRE_CHARGE_EXISTS);
        List<TreatmentCharge> chargesAtPre = new ArrayList<>(e.getCharges());

        e.removeCharge(chargeNumber);

        // POST4 chargeRemoved: charges = charges@pre->reject(c | c.chargeNumber = chargeNumber)
        chargesAtPre.removeIf(c -> c.getChargeNumber() == chargeNumber);
        Contract.ensure(e.getCharges().equals(chargesAtPre), OclConstraint.POST_CHARGE_REMOVED);
    }

    @Override
    public double calculateEstimate(String estimateNumber) {
        CostEstimate e = requireEstimate(estimateNumber);
        Contract.require(e.getStatus() == EstimateStatus.DRAFT, OclConstraint.PRE_ESTIMATE_IS_DRAFT);
        Contract.require(!e.getCharges().isEmpty(), OclConstraint.PRE_HAS_CHARGES);

        double result = e.calculateTotal();

        // POST5 totalCalculated: result = charges->iterate(c; total = 0 | total + c.calculateAmount())
        double total = 0;
        for (TreatmentCharge c : e.getCharges()) {
            total = total + c.calculateAmount();
        }
        Contract.ensure(Contract.sameAmount(result, total) && Contract.sameAmount(e.getTotalCost(), result)
                && e.getStatus() == EstimateStatus.CALCULATED, OclConstraint.POST_TOTAL_CALCULATED);
        return result;
    }

    @Override
    public void recordClientDecision(String estimateNumber, boolean agreed) {
        CostEstimate e = requireEstimate(estimateNumber);
        Contract.require(e.getStatus() == EstimateStatus.CALCULATED, OclConstraint.PRE_ESTIMATE_IS_CALCULATED);
        double totalAtPre = e.getTotalCost();                                   // totalCost@pre

        LocalDate today = LocalDate.now(clock);
        if (agreed) {                                                            // alt [agreed]
            e.accept(today);
        } else {                                                                 // alt [else]
            e.reject(today);
        }

        EstimateStatus expected = agreed ? EstimateStatus.ACCEPTED : EstimateStatus.REJECTED;
        Contract.ensure(e.getStatus() == expected && e.getDecisionDate() != null
                && Contract.sameAmount(e.getTotalCost(), totalAtPre), OclConstraint.POST_DECISION_RECORDED);
    }

    @Override
    public void reviseEstimate(String estimateNumber) {
        CostEstimate e = requireEstimate(estimateNumber);
        Contract.require(e.getStatus() == EstimateStatus.REJECTED, OclConstraint.PRE_ESTIMATE_IS_REJECTED);
        int revisionAtPre = e.getRevisionNumber();
        List<TreatmentCharge> chargesAtPre = new ArrayList<>(e.getCharges());

        e.reopen();

        Contract.ensure(e.getStatus() == EstimateStatus.DRAFT && e.getRevisionNumber() == revisionAtPre + 1
                && e.getTotalCost() == 0 && e.getDecisionDate() == null && e.getCharges().equals(chargesAtPre),
                OclConstraint.POST_ESTIMATE_REOPENED);
    }

    @Override
    public CostEstimate getEstimate(String estimateNumber) {
        CostEstimate result = requireEstimate(estimateNumber);
        Contract.ensure(result == estimate(estimateNumber), OclConstraint.POST_ESTIMATE_RETURNED);
        return result;
    }

    // ------------------------------------------------------------------
    // Invariants of the whole component
    // ------------------------------------------------------------------

    /**
     * Evaluates every class invariant of every object in the system and returns
     * the ones that do not hold. An empty list means the system is consistent.
     * This is the "OCL checker" of the project: the demo prints its result and the
     * unit tests assert that it is empty after each scenario.
     *
     * @return one message per violated invariant
     */
    public List<String> checkAllInvariants() {
        List<String> violations = new ArrayList<>();

        // INV4 uniqueCourseNumbers: each map key is the course's own number
        boolean keysMatch = courses.entrySet().stream()
                .allMatch(entry -> entry.getKey().equals(entry.getValue().getCourseNumber()));
        if (!keysMatch) {
            violations.add(new InvariantViolationException(OclConstraint.INV_UNIQUE_COURSE_NUMBERS).getMessage());
        }

        // INV5 uniqueEstimateNumbers: self.courses.costEstimate->forAll(e1, e2 | ...)
        Set<String> estimateNumbers = new HashSet<>();
        for (TreatmentCourse course : courses.values()) {
            CostEstimate e = course.getCostEstimate();
            if (e != null && !estimateNumbers.add(e.getEstimateNumber())) {
                violations.add(new InvariantViolationException(OclConstraint.INV_UNIQUE_ESTIMATE_NUMBERS).getMessage());
            }
        }

        // The class invariants of each course and estimate (INV1, INV3, INV6 to INV12).
        for (TreatmentCourse course : courses.values()) {
            collect(violations, course::checkInvariants);
            if (course.getCostEstimate() != null) {
                collect(violations, course.getCostEstimate()::checkInvariants);
            }
        }
        return violations;
    }

    private static void collect(List<String> violations, Runnable check) {
        try {
            check.run();
        } catch (InvariantViolationException ex) {
            violations.add(ex.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /**
     * OCL DEF1: {@code estimate(n) = self.courses.costEstimate->any(e | e.estimateNumber = n)}.
     * Navigation from the system to its courses and from each course to its estimate.
     */
    private CostEstimate estimate(String estimateNumber) {
        if (estimateNumber == null) {
            return null;
        }
        for (TreatmentCourse course : courses.values()) {
            CostEstimate e = course.getCostEstimate();
            if (e != null && e.getEstimateNumber().equals(estimateNumber)) {
                return e;
            }
        }
        return null;
    }

    /** Checks PRE3 estimateExists and returns the estimate. */
    private CostEstimate requireEstimate(String estimateNumber) {
        CostEstimate e = estimate(estimateNumber);
        Contract.require(e != null, OclConstraint.PRE_ESTIMATE_EXISTS);
        return e;
    }

    /**
     * Chooses the ConcreteImplementor of the Bridge for the payer of a course:
     * insurance pricing if the course is covered by a policy, self-pay otherwise
     * (one payer per estimate, assumption A1). This is the only place in the
     * program that decides between the two, so adding a new payment arrangement
     * means changing this method and adding one class, nothing else.
     */
    private PricingPolicy selectPricingPolicy(TreatmentCourse course) {
        if (course.isInsured()) {
            return new InsurancePricingPolicy(course.getInsurancePolicy());
        }
        return new SelfPayPricingPolicy();
    }

    /** Estimate numbers are generated in sequence: EST-0001, EST-0002, ... */
    private String nextEstimateNumber() {
        lastEstimateNumber++;
        return String.format("EST-%04d", lastEstimateNumber);
    }
}
