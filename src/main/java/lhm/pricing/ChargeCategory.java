package lhm.pricing;

/**
 * The three kinds of treatment item that are charged (A1 assumption A4).
 *
 * <p>The category is passed from a charge to its pricing policy as plain data,
 * so the pricing policy never has to test the class of the charge
 * (A1 section 5.3, "independence without type checks").</p>
 *
 * <p>It lives in the pricing package because it is part of the
 * {@link PricingPolicy} interface: both the charges (the abstraction side of the
 * Bridge) and the pricing policies (the implementor side) depend on it, and
 * placing it here avoids a cycle between those two packages.</p>
 */
public enum ChargeCategory {
    /** Consultations and check-ups. */
    CONSULTATION,
    /** Operations, performed by one or more practitioners. */
    OPERATION,
    /** Medicines and tablets, including vaccines (assumption A4). */
    MEDICINE
}
