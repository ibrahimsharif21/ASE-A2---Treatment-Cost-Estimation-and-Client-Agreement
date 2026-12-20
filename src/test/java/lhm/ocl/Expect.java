package lhm.ocl;

import static org.junit.Assert.assertSame;
import static org.junit.Assert.fail;

/**
 * Assertion helpers that check not only that an operation is refused, but that
 * it is refused by the right OCL constraint. This ties every negative test to a
 * line of the OCL specification.
 */
public final class Expect {

    private Expect() {
    }

    public static void precondition(OclConstraint expected, Runnable action) {
        try {
            action.run();
            fail("Expected pre-condition " + expected.getId() + " (" + expected.getName() + ") to be violated");
        } catch (PreconditionViolationException ex) {
            assertSame("wrong constraint", expected, ex.getConstraint());
        }
    }

    public static void invariant(OclConstraint expected, Runnable action) {
        try {
            action.run();
            fail("Expected invariant " + expected.getId() + " (" + expected.getName() + ") to be violated");
        } catch (InvariantViolationException ex) {
            assertSame("wrong constraint", expected, ex.getConstraint());
        }
    }
}
