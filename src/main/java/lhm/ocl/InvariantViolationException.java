package lhm.ocl;

/**
 * An object would be in a state that breaks a class invariant, for example a charge with a negative fee. The object is not created or the change is refused.
 */
public class InvariantViolationException extends ConstraintViolationException {

    private static final long serialVersionUID = 1L;

    public InvariantViolationException(OclConstraint constraint) {
        super("Invariant", constraint);
    }
}
