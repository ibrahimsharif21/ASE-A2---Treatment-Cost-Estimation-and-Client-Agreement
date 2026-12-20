package lhm.app;

import java.time.Clock;
import lhm.charging.ConsultationCharge;
import lhm.charging.MedicineCharge;
import lhm.charging.OperationCharge;
import lhm.charging.TreatmentCharge;
import lhm.estimation.CostEstimationInterface;
import lhm.estimation.CostEstimationSystem;
import lhm.ocl.ConstraintViolationException;
import lhm.ocl.OclConstraint;
import lhm.pricing.insurance.InsurancePricingPolicy;
import lhm.pricing.selfpay.SelfPayPricingPolicy;

/**
 * Entry point: a console demonstration of the use case Estimate Treatment Cost.
 *
 * <p>The brief does not require a GUI, so the program runs a scripted walk
 * through the A1 scenario on the seed data and prints each step:</p>
 * <ol>
 *   <li>the happy-day scenario for a self-paying client;</li>
 *   <li>an insured client who rejects the estimate, followed by Revise Cost Estimate;</li>
 *   <li>each alternate step of the scenario, showing the OCL constraint that refuses it;</li>
 *   <li>the Bridge pattern: one charge priced by both implementors;</li>
 *   <li>a final check of every class invariant.</li>
 * </ol>
 *
 * <p>Run with the argument {@code --ocl} to print the OCL specification instead.</p>
 */
public final class Main {

    private Main() {
    }

    /** Runs the demonstration, or prints the OCL catalogue when the first argument is {@code --ocl}. */
    public static void main(String[] args) {
        if (args.length > 0 && "--ocl".equals(args[0])) {
            printOclCatalogue();
            return;
        }
        CostEstimationSystem system = SeedData.createSystem(Clock.systemDefaultZone());
        // The demo talks to the component only through its provides interface (A1 Figure 5).
        CostEstimationInterface costEstimation = system;
        EstimatePrinter printer = new EstimatePrinter(System.out);

        heading("LHM Practice Management System - Estimate Treatment Cost (A2 demonstration)");

        heading("1. Happy-day scenario: self-paying client, course " + SeedData.SELF_PAY_COURSE);
        String est1 = costEstimation.createEstimate(SeedData.SELF_PAY_COURSE);
        say("createEstimate(" + SeedData.SELF_PAY_COURSE + ") returned " + est1);
        costEstimation.addCharge(est1, new ConsultationCharge("Physiotherapy assessment", 120.00, 3));
        costEstimation.addCharge(est1, new MedicineCharge("Anti-inflammatory tablets", 2.50, 30));
        say("Two charges added. calculateEstimate(" + est1 + ") = GBP "
                + money(costEstimation.calculateEstimate(est1)));
        costEstimation.recordClientDecision(est1, true);
        say("Client agreed: recordClientDecision(" + est1 + ", true)");
        printer.print(costEstimation.getEstimate(est1));

        heading("2. Insured client rejects the estimate, then Revise Cost Estimate (" + SeedData.THAMES_INSURED_COURSE + ")");
        String est2 = costEstimation.createEstimate(SeedData.THAMES_INSURED_COURSE);
        costEstimation.addCharge(est2, new ConsultationCharge("Orthopaedic consultation", 150.00, 2));
        costEstimation.addCharge(est2, new OperationCharge("Knee arthroscopy", 2500.00, 400.00, 3));
        costEstimation.addCharge(est2, new MedicineCharge("Tetanus vaccine", 45.00, 2));
        say("calculateEstimate(" + est2 + ") = GBP " + money(costEstimation.calculateEstimate(est2))
                + "  (Thames surcharges: 10% consultation, 15% operation, 5% medicine)");
        printer.print(costEstimation.getEstimate(est2));
        costEstimation.recordClientDecision(est2, false);
        say("Client rejected: status is now " + costEstimation.getEstimate(est2).getStatus());
        costEstimation.reviseEstimate(est2);
        say("reviseEstimate(" + est2 + "): back to DRAFT as revision "
                + costEstimation.getEstimate(est2).getRevisionNumber() + ", charges kept");
        costEstimation.removeCharge(est2, 2);
        costEstimation.addCharge(est2, new OperationCharge("Knee arthroscopy (reduced team)", 2500.00, 400.00, 2));
        say("Charge 2 replaced by an operation with two practitioners. New total = GBP "
                + money(costEstimation.calculateEstimate(est2)));
        costEstimation.recordClientDecision(est2, true);
        printer.print(costEstimation.getEstimate(est2));

        heading("3. Alternate steps: each is refused by an OCL constraint");
        attempt("1.1 course not found: createEstimate(\"TC-9999\")",
                () -> costEstimation.createEstimate("TC-9999"));
        attempt("1.1 course already has an estimate: createEstimate(" + SeedData.SELF_PAY_COURSE + ")",
                () -> costEstimation.createEstimate(SeedData.SELF_PAY_COURSE));
        String est3 = costEstimation.createEstimate(SeedData.ALBION_INSURED_COURSE);
        attempt("3.1 item details not valid: a medicine with quantity 0",
                () -> costEstimation.addCharge(est3, new MedicineCharge("Antibiotic course", 8.00, 0)));
        attempt("5.1 no treatment item entered: calculateEstimate(" + est3 + ")",
                () -> costEstimation.calculateEstimate(est3));
        attempt("1.2 decision before calculation: recordClientDecision(" + est3 + ", true)",
                () -> costEstimation.recordClientDecision(est3, true));
        attempt("A6 an accepted estimate cannot be changed: addCharge(" + est1 + ", ...)",
                () -> costEstimation.addCharge(est1, new ConsultationCharge("Follow-up check-up", 120.00, 1)));
        attempt("unknown estimate: getEstimate(\"EST-0999\")",
                () -> costEstimation.getEstimate("EST-0999"));

        heading("4. Bridge pattern: one operation charge, two pricing implementors");
        TreatmentCharge operation = new OperationCharge("Cataract surgery", 1800.00, 300.00, 2);
        say("Base amount (procedure fee + 2 practitioners): GBP " + money(operation.getBaseAmount()));
        operation.setPricingPolicy(new SelfPayPricingPolicy());
        say("Priced by SelfPayPricingPolicy:                  GBP " + money(operation.calculateAmount()));
        operation.setPricingPolicy(new InsurancePricingPolicy(SeedData.THAMES_POLICY));
        say("Priced by InsurancePricingPolicy (Thames, 15%):  GBP " + money(operation.calculateAmount()));
        operation.setPricingPolicy(new InsurancePricingPolicy(SeedData.ALBION_POLICY));
        say("Priced by InsurancePricingPolicy (Albion, 20%):  GBP " + money(operation.calculateAmount()));
        say("The charge class did not change; only the implementor behind the bridge did.");

        heading("5. OCL invariant check over the whole system");
        java.util.List<String> violations = system.checkAllInvariants();
        if (violations.isEmpty()) {
            say("All class invariants hold for " + system.getCourses().size() + " courses and their estimates.");
        } else {
            violations.forEach(v -> say("VIOLATION: " + v));
        }
    }

    /** Runs an action that is expected to be refused and prints the OCL constraint that refused it. */
    private static void attempt(String label, Runnable action) {
        try {
            action.run();
            say(label + "\n      -> accepted (unexpected)");
        } catch (ConstraintViolationException ex) {
            OclConstraint c = ex.getConstraint();
            say(label + "\n      -> refused by " + c.getKind().getKeyword() + " " + c.getId() + " " + c.getName()
                    + ": " + c.getDescription());
        }
    }

    private static void printOclCatalogue() {
        heading("OCL specification of Estimate Treatment Cost (" + OclConstraint.values().length + " statements)");
        for (OclConstraint c : OclConstraint.values()) {
            System.out.println("[" + c.getId() + "] " + c.getDescription());
            System.out.println(c.toOcl());
            System.out.println();
        }
    }

    private static void heading(String text) {
        System.out.println();
        System.out.println("== " + text);
    }

    private static void say(String text) {
        System.out.println("  " + text);
    }

    private static String money(double amount) {
        return String.format("%.2f", amount);
    }
}
