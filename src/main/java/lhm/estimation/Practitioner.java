package lhm.estimation;

import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;

/**
 * A practitioner of LHM. For a treatment course the practitioner plays the role contactPractitioner (A1 Table 9: a role name, not a separate class).
 *
 * <p>The object is immutable. Invariant INV19 (hasIdentity) requires a
 * number and a name.</p>
 */
public final class Practitioner {

    private final String staffNumber;
    private final String name;

    /** @throws lhm.ocl.InvariantViolationException if the number or the name is blank (INV19) */
    public Practitioner(String staffNumber, String name) {
        Contract.invariant(Contract.hasText(staffNumber) && Contract.hasText(name), OclConstraint.INV_PERSON_IDENTITY);
        this.staffNumber = staffNumber;
        this.name = name;
    }

    public String getStaffNumber() {
        return staffNumber;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name + " (" + staffNumber + ")";
    }
}
