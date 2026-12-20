package lhm.estimation;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import lhm.charging.TreatmentCharge;
import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;
import lhm.pricing.PricingPolicy;
import lhm.pricing.insurance.InsurancePricingPolicy;
import lhm.pricing.selfpay.SelfPayPricingPolicy;

/**
 * The cost estimate of a treatment course: central to the use case, with a
 * status that changes over its lifetime (A1 Table 9).
 *
 * <p>In the Bridge pattern this class plays the <b>Client</b> role: it uses the
 * abstraction by sending {@code calculateAmount()} to each of its charges and
 * adding up the results. It does not know which kind of charge or which
 * pricing policy it is dealing with (A1 Table 13).</p>
 *
 * <p><b>Composition</b> ("contains", 1 to 0..*): the estimate owns its charges.
 * The list is private and is only exposed read-only, a charge is numbered when
 * it is added and cannot join a second estimate, and a removed charge is
 * discarded together with its number.</p>
 *
 * <p><b>Identity, state and behaviour</b>: the estimate number never changes
 * (identity); status, total, revision number and decision date change (state)
 * only through the operations below (behaviour). Every operation checks its
 * OCL pre-condition first and the class invariants last.</p>
 */
public class CostEstimate {

    private final String estimateNumber;
    private final TreatmentCourse course;               // "is costed by", multiplicity 1
    private final List<TreatmentCharge> charges = new ArrayList<>();
    private EstimateStatus status = EstimateStatus.DRAFT;
    private double totalCost;                           // 0 while DRAFT (INV9)
    private int revisionNumber = 1;
    private LocalDate decisionDate;                     // null until the client decides (INV10)
    private int lastChargeNumber;                       // charge numbers are never reused

    /**
     * Creates a new, empty draft at revision 1. Package-private: estimates are
     * created only by {@link CostEstimationSystem#createEstimate(String)}.
     */
    CostEstimate(String estimateNumber, TreatmentCourse course) {
        if (course == null) {
            throw new IllegalArgumentException("An estimate belongs to a treatment course");
        }
        this.estimateNumber = estimateNumber;
        this.course = course;
        checkInvariants();
    }

    /**
     * Adds a charge to the draft and gives it the next charge number.
     *
     * <p>OCL PRE10: {@code self.status = DRAFT and charge->notEmpty() and
     * charge.chargeNumber = 0 and charge.pricingPolicy->notEmpty()}<br>
     * OCL POST9: {@code self.charges->size() = self.charges@pre->size() + 1 and
     * self.charges->includes(charge)}</p>
     */
    public void addCharge(TreatmentCharge charge) {
        Contract.require(status == EstimateStatus.DRAFT && charge != null
                && charge.getChargeNumber() == 0 && charge.hasPricingPolicy(), OclConstraint.PRE_ADD_TO_DRAFT);
        int sizeAtPre = charges.size();                 // charges@pre->size()

        charge.assignChargeNumber(++lastChargeNumber);
        charges.add(charge);

        Contract.ensure(charges.size() == sizeAtPre + 1 && charges.contains(charge),
                OclConstraint.POST_ADDED_TO_ESTIMATE);
        checkInvariants();
    }

    /**
     * Removes a charge from the draft. Because of composition, the removed charge
     * is not kept anywhere else.
     *
     * <p>OCL PRE11: draft and {@code self.charges->exists(c | c.chargeNumber = chargeNumber)}<br>
     * OCL POST10: one charge fewer and none with that number.</p>
     */
    public void removeCharge(int chargeNumber) {
        Contract.require(status == EstimateStatus.DRAFT && findCharge(chargeNumber) != null,
                OclConstraint.PRE_REMOVE_FROM_DRAFT);
        int sizeAtPre = charges.size();

        charges.remove(findCharge(chargeNumber));

        Contract.ensure(charges.size() == sizeAtPre - 1 && findCharge(chargeNumber) == null,
                OclConstraint.POST_REMOVED_FROM_ESTIMATE);
        checkInvariants();
    }

    /**
     * Calculates the estimated total: the included use case Calculate Treatment
     * Charges (A1 Table 8).
     *
     * <p>This is message passing and polymorphism at work: the same message,
     * {@code calculateAmount()}, is sent to every charge, and each charge works out
     * its own base amount and asks its own pricing policy to price it. There is
     * no {@code if (insured)} here any more; that check was removed by the Bridge
     * (A1 section 5.2, change 4).</p>
     *
     * <p>OCL PRE12: {@code self.status = DRAFT and self.charges->notEmpty()}<br>
     * OCL POST11: {@code result = self.charges->collect(c | c.calculateAmount())->sum()
     * and self.totalCost = result and self.status = CALCULATED}</p>
     *
     * @return the estimated total cost
     */
    public double calculateTotal() {
        Contract.require(status == EstimateStatus.DRAFT && !charges.isEmpty(), OclConstraint.PRE_CALCULATE_TOTAL);

        double total = 0;
        for (TreatmentCharge charge : charges) {        // loop [for each charge] in A1 Figure 3
            total += charge.calculateAmount();
        }
        totalCost = total;
        status = EstimateStatus.CALCULATED;

        // The post-condition is checked with an independent expression (a stream sum).
        double expected = charges.stream().mapToDouble(TreatmentCharge::calculateAmount).sum();
        Contract.ensure(Contract.sameAmount(totalCost, expected) && status == EstimateStatus.CALCULATED,
                OclConstraint.POST_CALCULATE_TOTAL);
        checkInvariants();
        return totalCost;
    }

    /**
     * Records the client's agreement (A1 Table 6, step 2).
     *
     * <p>OCL PRE13 {@code self.status = CALCULATED and decisionDate->notEmpty()};
     * POST12 {@code self.status = ACCEPTED and self.decisionDate = decisionDate}.</p>
     */
    public void accept(LocalDate decisionDate) {
        Contract.require(status == EstimateStatus.CALCULATED && decisionDate != null, OclConstraint.PRE_DECIDE);

        status = EstimateStatus.ACCEPTED;
        this.decisionDate = decisionDate;

        Contract.ensure(status == EstimateStatus.ACCEPTED && decisionDate.equals(this.decisionDate),
                OclConstraint.POST_ACCEPTED);
        checkInvariants();
    }

    /**
     * Records the client's rejection (A1 Table 6, alternate step 1.1).
     *
     * <p>OCL PRE13; POST13 {@code self.status = REJECTED and self.decisionDate = decisionDate}.</p>
     */
    public void reject(LocalDate decisionDate) {
        Contract.require(status == EstimateStatus.CALCULATED && decisionDate != null, OclConstraint.PRE_DECIDE);

        status = EstimateStatus.REJECTED;
        this.decisionDate = decisionDate;

        Contract.ensure(status == EstimateStatus.REJECTED && decisionDate.equals(this.decisionDate),
                OclConstraint.POST_REJECTED);
        checkInvariants();
    }

    /**
     * Reopens a rejected estimate as a draft so it can be revised (A1 Table 7, step 2).
     * The charges are kept, so the practitioner only adds or removes what changes.
     *
     * <p>OCL PRE14 {@code self.status = REJECTED};
     * POST14 {@code status = DRAFT and revisionNumber = revisionNumber@pre + 1 and
     * totalCost = 0 and decisionDate->isEmpty()}.</p>
     */
    public void reopen() {
        Contract.require(status == EstimateStatus.REJECTED, OclConstraint.PRE_REOPEN);
        int revisionAtPre = revisionNumber;              // revisionNumber@pre

        status = EstimateStatus.DRAFT;
        revisionNumber++;
        totalCost = 0;
        decisionDate = null;

        Contract.ensure(status == EstimateStatus.DRAFT && revisionNumber == revisionAtPre + 1
                && totalCost == 0 && decisionDate == null, OclConstraint.POST_REOPENED);
        checkInvariants();
    }

    /**
     * Checks every invariant of CostEstimate (INV6 to INV12). It is called at the
     * end of each operation above, and by
     * {@link CostEstimationSystem#checkAllInvariants()}.
     *
     * @throws lhm.ocl.InvariantViolationException naming the first invariant that fails
     */
    public void checkInvariants() {
        // INV11 revisionNumberPositive
        Contract.invariant(Contract.hasText(estimateNumber) && revisionNumber >= 1,
                OclConstraint.INV_REVISION_NUMBER);

        // INV6 uniqueChargeNumbers: forAll(c | c.chargeNumber >= 1) and no duplicates
        Set<Integer> numbers = new HashSet<>();
        boolean allUniqueAndPositive = charges.stream()
                .allMatch(c -> c.getChargeNumber() >= 1 && numbers.add(c.getChargeNumber()));
        Contract.invariant(allUniqueAndPositive, OclConstraint.INV_UNIQUE_CHARGE_NUMBERS);

        boolean draft = status == EstimateStatus.DRAFT;
        // INV7 chargesOnceCalculated: status <> DRAFT implies charges->size() >= 1
        Contract.invariant(draft || !charges.isEmpty(), OclConstraint.INV_CHARGES_ONCE_CALCULATED);

        // INV8 totalMatchesCharges: status <> DRAFT implies totalCost = charges->collect(calculateAmount())->sum()
        Contract.invariant(draft || Contract.sameAmount(totalCost,
                charges.stream().mapToDouble(TreatmentCharge::calculateAmount).sum()),
                OclConstraint.INV_TOTAL_MATCHES_CHARGES);

        // INV9 draftTotalIsZero
        Contract.invariant(!draft || totalCost == 0, OclConstraint.INV_DRAFT_TOTAL_ZERO);

        // INV10 decisionDateOnlyWhenDecided: (ACCEPTED or REJECTED) = decisionDate->notEmpty()
        boolean decided = status == EstimateStatus.ACCEPTED || status == EstimateStatus.REJECTED;
        Contract.invariant(decided == (decisionDate != null), OclConstraint.INV_DECISION_DATE);

        // INV12 pricingMatchesPayer: navigation self.course.insurancePolicy and oclIsTypeOf
        Contract.invariant(charges.stream().allMatch(this::isPricedForPayer), OclConstraint.INV_PRICING_MATCHES_PAYER);
    }

    /**
     * OCL: if self.course.insurancePolicy->notEmpty()
     * then c.pricingPolicy.oclIsTypeOf(InsurancePricingPolicy) and its policy is the course's policy
     * else c.pricingPolicy.oclIsTypeOf(SelfPayPricingPolicy) endif.
     * {@code getClass() == X.class} is the Java equivalent of {@code oclIsTypeOf}.
     */
    private boolean isPricedForPayer(TreatmentCharge charge) {
        PricingPolicy policy = charge.getPricingPolicy();
        if (course.isInsured()) {
            return policy != null && policy.getClass() == InsurancePricingPolicy.class
                    && ((InsurancePricingPolicy) policy).getInsurancePolicy() == course.getInsurancePolicy();
        }
        return policy != null && policy.getClass() == SelfPayPricingPolicy.class;
    }

    /** @return the charge with that number, or {@code null} if there is none. */
    public TreatmentCharge findCharge(int chargeNumber) {
        for (TreatmentCharge charge : charges) {
            if (charge.getChargeNumber() == chargeNumber) {
                return charge;
            }
        }
        return null;
    }

    public String getEstimateNumber() {
        return estimateNumber;
    }

    public TreatmentCourse getCourse() {
        return course;
    }

    /** @return the charges as a read-only list, so callers cannot bypass addCharge()/removeCharge(). */
    public List<TreatmentCharge> getCharges() {
        return Collections.unmodifiableList(charges);
    }

    public EstimateStatus getStatus() {
        return status;
    }

    public double getTotalCost() {
        return totalCost;
    }

    public int getRevisionNumber() {
        return revisionNumber;
    }

    /** @return the date of the client's decision, or {@code null} if the client has not decided. */
    public LocalDate getDecisionDate() {
        return decisionDate;
    }

    @Override
    public String toString() {
        return "Estimate " + estimateNumber + " rev " + revisionNumber + " [" + status + "]";
    }
}
