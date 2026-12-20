package lhm;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Shared test data. A fixed clock makes the decision date predictable, so the
 * tests give the same result on every run and on every computer.
 */
public final class TestData {

    /** The date every test treats as "today". */
    public static final LocalDate TODAY = LocalDate.of(2026, 12, 15);

    /** A clock that always reads 15 December 2026, 10:00 UTC. */
    public static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-12-15T10:00:00Z"), ZoneOffset.UTC);

    /** Tolerance for comparing money amounts held as doubles. */
    public static final double DELTA = 0.001;

    private TestData() {
    }
}
