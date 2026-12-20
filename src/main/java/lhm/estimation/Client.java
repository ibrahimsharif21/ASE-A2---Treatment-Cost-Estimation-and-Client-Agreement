package lhm.estimation;

import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;

/**
 * A client of LHM (the case study's word for a patient). A Client undergoes 0..* treatment courses. The association is navigated from TreatmentCourse to Client only, because this use case never needs to list a client's courses.
 *
 * <p>The object is immutable. Invariant INV19 (hasIdentity) requires a
 * number and a name.</p>
 */
public final class Client {

    private final String clientNumber;
    private final String name;

    /** @throws lhm.ocl.InvariantViolationException if the number or the name is blank (INV19) */
    public Client(String clientNumber, String name) {
        Contract.invariant(Contract.hasText(clientNumber) && Contract.hasText(name), OclConstraint.INV_PERSON_IDENTITY);
        this.clientNumber = clientNumber;
        this.name = name;
    }

    public String getClientNumber() {
        return clientNumber;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name + " (" + clientNumber + ")";
    }
}
