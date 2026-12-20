package lhm.ocl;

/**
 * An operation finished but did not deliver what its post-condition promises. This indicates a defect in the implementation, so it should never happen in a correct program.
 */
public class PostconditionViolationException extends ConstraintViolationException {

    private static final long serialVersionUID = 1L;

    public PostconditionViolationException(OclConstraint constraint) {
        super("Post-condition", constraint);
    }
}
