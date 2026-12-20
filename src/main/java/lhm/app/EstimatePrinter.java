package lhm.app;

import java.io.PrintStream;
import lhm.charging.TreatmentCharge;
import lhm.estimation.CostEstimate;
import lhm.estimation.TreatmentCourse;

/**
 * Prints an estimate as a small table on the console (A1 scenario step 7:
 * "System displays each charge and the estimated total cost").
 *
 * <p>Display is kept out of the domain classes so that they stay focused on
 * their own responsibility (high cohesion). A GUI is not required by the brief.</p>
 */
public final class EstimatePrinter {

    private final PrintStream out;

    public EstimatePrinter(PrintStream out) {
        this.out = out;
    }

    /** Prints the header, one line per charge and the estimated total of an estimate. */
    public void print(CostEstimate estimate) {
        TreatmentCourse course = estimate.getCourse();
        out.printf("  %s, revision %d, status %s%n", estimate.getEstimateNumber(),
                estimate.getRevisionNumber(), estimate.getStatus());
        out.printf("  Course %s | Client %s | Contact practitioner %s%n", course.getCourseNumber(),
                course.getClient(), course.getContactPractitioner().getName());
        out.printf("  Payer: %s%n", course.isInsured() ? course.getInsurancePolicy() : "the client (self-pay)");
        out.println("  ---------------------------------------------------------------------------------------------------------");
        out.printf("  %-3s %-12s %-32s %-32s %10s %10s%n", "#", "Category", "Description", "Details", "Base", "Amount");
        for (TreatmentCharge charge : estimate.getCharges()) {
            String amount = charge.hasPricingPolicy() ? String.format("%10.2f", charge.calculateAmount()) : "";
            out.printf("  %-3d %-12s %-32s %-32s %10.2f %s%n", charge.getChargeNumber(), charge.getCategory(),
                    shorten(charge.getDescription(), 32), shorten(charge.getDetails(), 32), charge.getBaseAmount(),
                    amount);
        }
        out.println("  ---------------------------------------------------------------------------------------------------------");
        out.printf("  Estimated total cost: GBP %.2f%s%n", estimate.getTotalCost(),
                estimate.getDecisionDate() == null ? "" : "   (decision recorded " + estimate.getDecisionDate() + ")");
    }

    private static String shorten(String text, int width) {
        return text.length() <= width ? text : text.substring(0, width - 1) + ".";
    }
}
