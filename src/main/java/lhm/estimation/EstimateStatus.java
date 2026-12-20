package lhm.estimation;

/**
 * The life cycle of a cost estimate (A1 class diagram).
 *
 * <pre>
 *   DRAFT --calculateTotal()--> CALCULATED --accept()--> ACCEPTED (final, assumption A6)
 *     ^                              |
 *     |                           reject()
 *     +---------reopen()------- REJECTED
 * </pre>
 *
 * <p>Only {@link CostEstimate} can change its status, through the operations
 * shown above, so no other class can put an estimate into an invalid state
 * (encapsulation, A1 section 3.5).</p>
 */
public enum EstimateStatus {
    DRAFT,
    CALCULATED,
    ACCEPTED,
    REJECTED
}
