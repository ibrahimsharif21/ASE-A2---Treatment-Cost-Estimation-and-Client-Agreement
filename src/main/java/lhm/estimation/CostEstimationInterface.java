package lhm.estimation;

import lhm.charging.TreatmentCharge;

/**
 * The <b>provides interface</b> of the CostEstimation component (A1 Task 5,
 * Figure 5): the seven system operations of A1 Table 11.
 *
 * <p>Other parts of the LHM system, such as a web front end or the
 * Notification component, depend only on this interface and not on the classes
 * inside the component, so those classes can change without affecting them.
 * The pre- and post-conditions below are the contract of the component; their
 * OCL form is in {@link lhm.ocl.OclConstraint} and docs/OCL_Specification.md.</p>
 *
 * <p>Every operation throws {@link lhm.ocl.PreconditionViolationException} when
 * its pre-condition is not met; nothing is changed in that case.</p>
 */
public interface CostEstimationInterface {

    /**
     * Step 1-2 of Prepare Cost Estimate.
     * pre: the course exists (PRE1) and has no estimate (PRE2).
     * post: a new DRAFT estimate at revision 1 with no charges is linked to the course (POST1).
     *
     * @return the new estimate number
     */
    String createEstimate(String courseNumber);

    /**
     * Steps 3-4: add one treatment item.
     * pre: the estimate exists (PRE3), is DRAFT (PRE4) and the charge is new (PRE5).
     * post: the charge is in the estimate with the next number (POST2) and is priced for the payer (POST3).
     */
    void addCharge(String estimateNumber, TreatmentCharge charge);

    /**
     * Revise Cost Estimate, step 3.
     * pre: PRE3, PRE4 and the charge exists (PRE6). post: that charge is removed (POST4).
     */
    void removeCharge(String estimateNumber, int chargeNumber);

    /**
     * Steps 5-7: include Calculate Treatment Charges.
     * pre: PRE3, PRE4 and at least one charge (PRE7).
     * post: the total is the sum of the charge amounts and the status is CALCULATED (POST5).
     *
     * @return the estimated total cost
     */
    double calculateEstimate(String estimateNumber);

    /**
     * Record Client Decision.
     * pre: PRE3 and the estimate is CALCULATED (PRE8).
     * post: ACCEPTED if agreed, otherwise REJECTED; the date is recorded; the total is unchanged (POST6).
     */
    void recordClientDecision(String estimateNumber, boolean agreed);

    /**
     * Revise Cost Estimate (extends Record Client Decision when the client rejects).
     * pre: PRE3 and the estimate is REJECTED (PRE9).
     * post: DRAFT, revision + 1, total 0, no decision date, charges kept (POST7).
     */
    void reviseEstimate(String estimateNumber);

    /**
     * Query used to display an estimate (step 7).
     * pre: PRE3. post: the estimate is returned and nothing is changed (POST8).
     */
    CostEstimate getEstimate(String estimateNumber);
}
