package lhm.ocl;

/**
 * The caller did not meet a pre-condition, so the operation was refused and nothing was changed.
 */
public class PreconditionViolationException extends ConstraintViolationException {

    private static final long serialVersionUID = 1L;

    public PreconditionViolationException(OclConstraint constraint) {
        super("Pre-condition", constraint);
    }
}
