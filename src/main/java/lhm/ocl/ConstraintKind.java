package lhm.ocl;

/**
 * The kinds of OCL statement used in the specification.
 *
 * <p>The module slides (9.1 and 10.1) use three kinds of constraint: an
 * invariant ({@code inv}) that must hold for every object of a class at all
 * stable times, a pre-condition ({@code pre}) that the caller must satisfy
 * before an operation, and a post-condition ({@code post}) that the operation
 * guarantees afterwards. {@code def} introduces a helper expression that the
 * other constraints reuse.</p>
 */
public enum ConstraintKind {
    INVARIANT("inv"),
    PRECONDITION("pre"),
    POSTCONDITION("post"),
    DEFINITION("def");

    private final String keyword;

    ConstraintKind(String keyword) {
        this.keyword = keyword;
    }

    /** @return the OCL keyword for this kind, for example {@code pre}. */
    public String getKeyword() {
        return keyword;
    }
}
