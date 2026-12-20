package lhm.charging;

import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;
import lhm.pricing.ChargeCategory;

/**
 * A <b>RefinedAbstraction</b>: a charge for an operation (or vaccination
 * procedure) that may involve several surgeons and consultants.
 * Base amount = procedure fee + practitioner fee x number of practitioners.
 */
public class OperationCharge extends TreatmentCharge {

    private final double procedureFee;
    private final double practitionerFee;
    private final int numberOfPractitioners;

    /**
     * @throws lhm.ocl.InvariantViolationException if a fee is negative or fewer
     *         than one practitioner is given (INV15), or the description is blank (INV13)
     */
    public OperationCharge(String description, double procedureFee, double practitionerFee,
                           int numberOfPractitioners) {
        super(description);
        Contract.invariant(procedureFee >= 0 && practitionerFee >= 0 && numberOfPractitioners >= 1,
                OclConstraint.INV_OPERATION_VALUES);
        this.procedureFee = procedureFee;
        this.practitionerFee = practitionerFee;
        this.numberOfPractitioners = numberOfPractitioners;
    }

    /** OCL POST19: {@code result = self.procedureFee + self.practitionerFee * self.numberOfPractitioners}. */
    @Override
    protected double calculateBaseAmount() {
        return procedureFee + practitionerFee * numberOfPractitioners;
    }

    @Override
    public ChargeCategory getCategory() {
        return ChargeCategory.OPERATION;
    }

    @Override
    public String getDetails() {
        return String.format("%.2f + %d practitioner(s) x %.2f", procedureFee, numberOfPractitioners,
                practitionerFee);
    }

    public double getProcedureFee() {
        return procedureFee;
    }

    public double getPractitionerFee() {
        return practitionerFee;
    }

    public int getNumberOfPractitioners() {
        return numberOfPractitioners;
    }
}
