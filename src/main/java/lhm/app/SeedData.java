package lhm.app;

import java.time.Clock;
import java.time.LocalDate;
import lhm.estimation.Client;
import lhm.estimation.CostEstimationSystem;
import lhm.estimation.Practitioner;
import lhm.estimation.TreatmentCourse;
import lhm.pricing.insurance.InsurancePolicy;

/**
 * Seed data for the demonstration and the tests.
 *
 * <p>The case study gives no prices or rates, so every value here is example
 * data (A1 assumption A5). The names of people and insurers are invented.</p>
 *
 * <table border="1">
 *   <caption>Seed treatment courses</caption>
 *   <tr><th>Course</th><th>Client</th><th>Contact practitioner</th><th>Payer</th></tr>
 *   <tr><td>TC-1001</td><td>Amira Hassan</td><td>Dr Sarah Collins</td><td>Client (self-pay)</td></tr>
 *   <tr><td>TC-1002</td><td>James Whitfield</td><td>Dr Omar Farouk</td><td>Thames Health Insurance</td></tr>
 *   <tr><td>TC-1003</td><td>Priya Nair</td><td>Dr Sarah Collins</td><td>Albion Medical Cover</td></tr>
 *   <tr><td>TC-1004</td><td>Amira Hassan</td><td>Dr Omar Farouk</td><td>Client (self-pay)</td></tr>
 * </table>
 */
public final class SeedData {

    public static final String SELF_PAY_COURSE = "TC-1001";
    public static final String THAMES_INSURED_COURSE = "TC-1002";
    public static final String ALBION_INSURED_COURSE = "TC-1003";
    public static final String SECOND_SELF_PAY_COURSE = "TC-1004";

    /** Thames Health Insurance: 10% on consultations, 15% on operations, 5% on medicines. */
    public static final InsurancePolicy THAMES_POLICY =
            new InsurancePolicy("POL-7781", "Thames Health Insurance", 0.10, 0.15, 0.05);

    /** Albion Medical Cover: 8% on consultations, 20% on operations, no surcharge on medicines. */
    public static final InsurancePolicy ALBION_POLICY =
            new InsurancePolicy("POL-3304", "Albion Medical Cover", 0.08, 0.20, 0.00);

    private SeedData() {
    }

    /**
     * Builds a system that manages the four seed courses.
     *
     * @param clock the clock used to date decisions (a fixed clock in tests)
     * @return a system with no estimates yet
     */
    public static CostEstimationSystem createSystem(Clock clock) {
        Client amira = new Client("C-001", "Amira Hassan");
        Client james = new Client("C-002", "James Whitfield");
        Client priya = new Client("C-003", "Priya Nair");
        Practitioner collins = new Practitioner("P-101", "Dr Sarah Collins");
        Practitioner farouk = new Practitioner("P-102", "Dr Omar Farouk");

        CostEstimationSystem system = new CostEstimationSystem(clock);
        system.addTreatmentCourse(new TreatmentCourse(SELF_PAY_COURSE, LocalDate.of(2026, 12, 1),
                amira, collins, null));
        system.addTreatmentCourse(new TreatmentCourse(THAMES_INSURED_COURSE, LocalDate.of(2026, 12, 3),
                james, farouk, THAMES_POLICY));
        system.addTreatmentCourse(new TreatmentCourse(ALBION_INSURED_COURSE, LocalDate.of(2026, 12, 7),
                priya, collins, ALBION_POLICY));
        system.addTreatmentCourse(new TreatmentCourse(SECOND_SELF_PAY_COURSE, LocalDate.of(2026, 12, 10),
                amira, farouk, null));
        return system;
    }
}
