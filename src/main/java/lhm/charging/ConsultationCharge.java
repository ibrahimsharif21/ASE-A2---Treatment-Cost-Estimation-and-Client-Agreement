package lhm.charging;

import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;
import lhm.pricing.ChargeCategory;

/**
 * A <b>RefinedAbstraction</b>: a charge for consultations and check-ups.
 * Base amount = session fee x number of sessions.
 */
public class ConsultationCharge extends TreatmentCharge {

    private final double sessionFee;
    private final int numberOfSessions;

    /**
     * @throws lhm.ocl.InvariantViolationException if the fee is negative or fewer
     *         than one session is given (INV14), or the description is blank (INV13)
     */
    public ConsultationCharge(String description, double sessionFee, int numberOfSessions) {
        super(description);
        Contract.invariant(sessionFee >= 0 && numberOfSessions >= 1, OclConstraint.INV_CONSULTATION_VALUES);
        this.sessionFee = sessionFee;
        this.numberOfSessions = numberOfSessions;
    }

    /** OCL POST19: {@code result = self.sessionFee * self.numberOfSessions}. */
    @Override
    protected double calculateBaseAmount() {
        return sessionFee * numberOfSessions;
    }

    @Override
    public ChargeCategory getCategory() {
        return ChargeCategory.CONSULTATION;
    }

    @Override
    public String getDetails() {
        return String.format("%d session(s) x %.2f", numberOfSessions, sessionFee);
    }

    public double getSessionFee() {
        return sessionFee;
    }

    public int getNumberOfSessions() {
        return numberOfSessions;
    }
}
