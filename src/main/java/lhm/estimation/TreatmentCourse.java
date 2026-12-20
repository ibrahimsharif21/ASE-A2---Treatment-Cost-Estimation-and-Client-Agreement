package lhm.estimation;

import java.time.LocalDate;
import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;
import lhm.pricing.insurance.InsurancePolicy;

/**
 * A treatment course: the thing being costed (A1 Table 9). It links the client,
 * the contact practitioner and the payer.
 *
 * <p>The associations of the A1 class diagram are implemented as references,
 * following the module's "Object Oriented Programming" slides:</p>
 * <ul>
 *   <li>{@code undergoes}: Client 1 - 0..* TreatmentCourse, a required reference ({@link #client});</li>
 *   <li>{@code allocated to}: Practitioner 1 - 0..* TreatmentCourse, role contactPractitioner;</li>
 *   <li>{@code is covered by}: 0..* - 0..1 InsurancePolicy, an optional reference (null = the client pays);</li>
 *   <li>{@code is costed by}: 1 - 0..1 CostEstimate, an optional reference that is set once.</li>
 * </ul>
 * <p>A multiplicity of 1 becomes a reference that must not be null (checked by
 * INV1); 0..1 becomes a reference that may be null (INV2, INV3). In Java a
 * single reference can never hold more than one object, so the upper bound of
 * these multiplicities is guaranteed by the type itself.</p>
 */
public class TreatmentCourse {

    private final String courseNumber;
    private final LocalDate startDate;
    private final Client client;
    private final Practitioner contactPractitioner;
    private final InsurancePolicy insurancePolicy;   // 0..1: null means the client pays
    private CostEstimate costEstimate;               // 0..1: null until an estimate is created

    /**
     * Creates a course whose cost is paid by an insurance policy, or by the client
     * if {@code insurancePolicy} is null.
     *
     * @throws lhm.ocl.InvariantViolationException if the number, the client or the
     *         contact practitioner is missing (INV1)
     */
    public TreatmentCourse(String courseNumber, LocalDate startDate, Client client,
                           Practitioner contactPractitioner, InsurancePolicy insurancePolicy) {
        Contract.invariant(Contract.hasText(courseNumber) && client != null && contactPractitioner != null,
                OclConstraint.INV_COURSE_PARTICIPANTS);
        this.courseNumber = courseNumber;
        this.startDate = startDate;
        this.client = client;
        this.contactPractitioner = contactPractitioner;
        this.insurancePolicy = insurancePolicy;
    }

    /** @return true if the course is covered by an insurance policy (A1 Figure 2). */
    public boolean isInsured() {
        return insurancePolicy != null;
    }

    /** @return the insurance policy, or {@code null} when the client pays. */
    public InsurancePolicy getInsurancePolicy() {
        return insurancePolicy;
    }

    /**
     * Links the course to its estimate. Package-private, so only the estimation
     * package (the system class) can create the link, and only once (INV3).
     */
    void attachEstimate(CostEstimate estimate) {
        if (this.costEstimate != null) {
            throw new IllegalStateException("Course " + courseNumber + " already has an estimate");
        }
        this.costEstimate = estimate;
        checkInvariants();
    }

    /**
     * Checks the invariants of this class (INV1 and INV3). INV2 needs no run-time
     * check: a single Java reference cannot refer to more than one policy.
     *
     * @throws lhm.ocl.InvariantViolationException if an invariant does not hold
     */
    public void checkInvariants() {
        Contract.invariant(Contract.hasText(courseNumber) && client != null && contactPractitioner != null,
                OclConstraint.INV_COURSE_PARTICIPANTS);
        // OCL: self.costEstimate->forAll(e | e.course = self)
        Contract.invariant(costEstimate == null || costEstimate.getCourse() == this,
                OclConstraint.INV_COURSE_ESTIMATE_LINK);
    }

    public String getCourseNumber() {
        return courseNumber;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public Client getClient() {
        return client;
    }

    public Practitioner getContactPractitioner() {
        return contactPractitioner;
    }

    /** @return the estimate, or {@code null} if none has been created yet. */
    public CostEstimate getCostEstimate() {
        return costEstimate;
    }

    @Override
    public String toString() {
        return "Course " + courseNumber + " for " + client.getName();
    }
}
