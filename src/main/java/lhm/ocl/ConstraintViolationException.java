package lhm.ocl;

/**
 * Thrown when the Java implementation detects that an OCL constraint is not met.
 *
 * <p>Java cannot execute OCL directly, so each OCL statement in
 * {@link OclConstraint} is implemented by hand as a Java boolean expression.
 * When that expression is false, one of the three subclasses of this
 * exception is thrown. The exception carries the constraint itself, so a
 * caller (or a unit test) can see exactly which business rule was broken.</p>
 *
 * <p>It is an unchecked exception because a broken contract is a programming
 * or input error that the caller should prevent, not a normal outcome.</p>
 */
public abstract class ConstraintViolationException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    private final OclConstraint constraint;

    protected ConstraintViolationException(String prefix, OclConstraint constraint) {
        super(prefix + " " + constraint.getId() + " (" + constraint.getName() + ") violated: "
                + constraint.getDescription());
        this.constraint = constraint;
    }

    /** @return the OCL constraint that was violated. */
    public OclConstraint getConstraint() {
        return constraint;
    }
}
