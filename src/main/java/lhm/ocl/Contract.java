package lhm.ocl;

/**
 * Turns OCL constraints into run-time checks ("design by contract").
 *
 * <p>Java has no built-in OCL engine, so this project implements every OCL
 * statement manually: the OCL expression is translated into an equivalent
 * Java boolean expression, and that expression is passed to one of the three
 * methods below together with the {@link OclConstraint} it implements.</p>
 *
 * <ul>
 *   <li>{@link #require} checks a pre-condition at the start of an operation.
 *       If it fails, the caller broke the contract and nothing is changed.</li>
 *   <li>{@link #ensure} checks a post-condition at the end of an operation.
 *       If it fails, the operation itself is faulty.</li>
 *   <li>{@link #invariant} checks a class invariant after an object is created
 *       or changed.</li>
 * </ul>
 *
 * <p>Typical translations used in this project:
 * {@code forAll} becomes {@code stream().allMatch(...)}, {@code exists}
 * becomes {@code anyMatch(...)}, {@code size()} becomes {@code size()},
 * {@code iterate}/{@code sum()} becomes a loop or {@code mapToDouble().sum()},
 * {@code a implies b} becomes {@code !a || b}, and a value written
 * {@code x@pre} is copied into a local variable before the operation runs.</p>
 *
 * <p>The class is a utility, so it cannot be instantiated.</p>
 */
public final class Contract {

    /** Money amounts are doubles (as in the A1 class diagram), so equality uses a small tolerance. */
    public static final double TOLERANCE = 1e-6;

    private Contract() {
    }

    /** Checks a pre-condition. @throws PreconditionViolationException if {@code condition} is false */
    public static void require(boolean condition, OclConstraint constraint) {
        checkKind(constraint, ConstraintKind.PRECONDITION);
        if (!condition) {
            throw new PreconditionViolationException(constraint);
        }
    }

    /** Checks a post-condition. @throws PostconditionViolationException if {@code condition} is false */
    public static void ensure(boolean condition, OclConstraint constraint) {
        checkKind(constraint, ConstraintKind.POSTCONDITION);
        if (!condition) {
            throw new PostconditionViolationException(constraint);
        }
    }

    /** Checks a class invariant. @throws InvariantViolationException if {@code condition} is false */
    public static void invariant(boolean condition, OclConstraint constraint) {
        checkKind(constraint, ConstraintKind.INVARIANT);
        if (!condition) {
            throw new InvariantViolationException(constraint);
        }
    }

    /** OCL {@code a = b} for Real values, allowing for floating-point rounding. */
    public static boolean sameAmount(double a, double b) {
        return Math.abs(a - b) < TOLERANCE;
    }

    /** OCL {@code s.size() > 0} for a String that may also be undefined (null). */
    public static boolean hasText(String s) {
        return s != null && !s.trim().isEmpty();
    }

    /**
     * Guards against a programming slip such as checking a post-condition with
     * {@code require}. This keeps the code honest about what kind of rule it checks.
     */
    private static void checkKind(OclConstraint constraint, ConstraintKind expected) {
        if (constraint.getKind() != expected) {
            throw new IllegalArgumentException(constraint.getId() + " is a " + constraint.getKind()
                    + ", not a " + expected);
        }
    }
}
