package lhm.ocl;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.Test;

/**
 * Tests of the OCL catalogue itself and of the Contract mechanism, including a
 * traceability check: every OCL statement must be implemented somewhere in the
 * production code, apart from the few that are deliberately verified by unit
 * tests only (documented in docs/OCL_Specification.md).
 */
public class OclCatalogueTest {

    /**
     * Statements with no run-time check: DEF1 is a helper definition, INV2 is
     * guaranteed by Java's single-valued reference type, and POST18/POST19 restate
     * the method body, so they are verified by PricingPolicyTest and TreatmentChargeTest.
     */
    private static final Set<OclConstraint> VERIFIED_BY_TESTS_ONLY = EnumSet.of(
            OclConstraint.DEF_ESTIMATE, OclConstraint.INV_COURSE_ONE_PAYER,
            OclConstraint.POST_SURCHARGE_RATE, OclConstraint.POST_BASE_AMOUNT);

    @Test
    public void identifiersAndNamesAreUnique() {
        Set<String> ids = new HashSet<>();
        for (OclConstraint c : OclConstraint.values()) {
            assertTrue("duplicate id " + c.getId(), ids.add(c.getId()));
        }
    }

    @Test
    public void everyExpressionUsesTheKeywordOfItsKind() {
        for (OclConstraint c : OclConstraint.values()) {
            String text = c.toOcl();
            assertTrue(c.getId() + " should start with a context", text.startsWith("context "));
            assertTrue(c.getId() + " should contain '" + c.getKind().getKeyword() + "'",
                    text.contains(c.getKind().getKeyword()));
        }
    }

    @Test(expected = IllegalArgumentException.class)
    public void contractRefusesAConstraintOfTheWrongKind() {
        Contract.require(true, OclConstraint.INV_CHARGE_DESCRIPTION);   // an invariant is not a pre-condition
    }

    @Test
    public void violationCarriesTheConstraint() {
        try {
            Contract.ensure(false, OclConstraint.POST_SELF_PAY_PRICING);
        } catch (PostconditionViolationException ex) {
            assertEquals(OclConstraint.POST_SELF_PAY_PRICING, ex.getConstraint());
            assertTrue(ex.getMessage().contains("POST16"));
            return;
        }
        throw new AssertionError("no exception");
    }

    @Test
    public void everyConstraintIsImplementedInTheProductionCode() throws IOException {
        Path sources = Paths.get("src", "main", "java");
        assumeTrue("run from the project folder to check traceability", Files.isDirectory(sources));
        String code;
        try (Stream<Path> files = Files.walk(sources)) {
            code = files.filter(p -> p.toString().endsWith(".java"))
                    .filter(p -> !p.getFileName().toString().equals("OclConstraint.java"))
                    .map(OclCatalogueTest::read)
                    .collect(Collectors.joining("\n"));
        }
        Set<OclConstraint> notReferenced = EnumSet.noneOf(OclConstraint.class);
        for (OclConstraint c : OclConstraint.values()) {
            if (!code.contains("OclConstraint." + c.name())) {
                notReferenced.add(c);
            }
        }
        assertEquals(VERIFIED_BY_TESTS_ONLY, notReferenced);
    }

    private static String read(Path file) {
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
