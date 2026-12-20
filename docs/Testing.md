# Testing documentation: Estimate Treatment Cost

Assignment 2, Task 3 (Unit tests: software testing, documentation and
verification). This document describes the test strategy, the test data, the
TDD approach, how to run the tests, and the genuine results of the last run.

## 1. Results of the last run

| Item | Value |
|---|---|
| Date of run | 19 December 2026 |
| Tests run | 77 |
| Passed | 77 |
| Failed | 0 |
| Skipped | 0 |
| Total time | 126 ms |
| Test framework | JUnit 4.13.2 with Hamcrest 1.3 |
| How it was run | `javac --release 11` with all lint warnings switched on (no warnings), then `org.junit.runner.JUnitCore` on OpenJDK 21. This is the same as `run-tests.sh`. |

These numbers come from an actual run of the test suite. The per-test results
are in section 7. The tests were **not** run through Maven or inside NetBeans
when this document was written, because the build machine had no internet
connection to download Maven's plugins. Section 8 explains how to repeat the
run in NetBeans.

## 2. Test strategy

The tests follow the levels in the module's Software Testing lecture (the V
model). Each level checks the work of the level of design it corresponds to:

| Level | What is tested | Test classes | Approach |
|---|---|---|---|
| Unit | One class or one small group of classes on its own | `PricingPolicyTest`, `TreatmentChargeTest`, `CostEstimateTest`, `OclCatalogueTest` | White box. The tests know the class's internals, for example `CostEstimateTest` uses the package-private constructor. |
| Integration | The component through its seven system operations, with all classes working together | `CostEstimationSystemTest` | Grey box: bottom-up integration on the seed data. |
| System | A complete path through the A1 use case, through the provides interface only | `UseCaseScenarioTest` | Black box: the test sees only `CostEstimationInterface`, as a user interface would. |

Test cases were designed with the techniques from the lecture:

- **Specification-based tests.** Every pre-condition in the OCL specification
  has at least one negative test that breaks it. The test then checks that the
  operation was refused by that exact constraint (`Expect.precondition(...)`),
  not just that some exception was thrown. Every post-condition has at least
  one positive test with a value worked out by hand.
- **Equivalence partitioning.** Self-pay versus insured courses, the two
  insurers, and the three kinds of charge are each tested as separate
  partitions.
- **Boundary values.** The lowest valid values (fee 0, quantity 1, surcharge
  rate 0, one charge) are accepted. The values just outside them (quantity 0,
  fee -0.01, an empty estimate) are refused.
- **State-based tests.** Every transition of the estimate's life cycle (DRAFT,
  CALCULATED, ACCEPTED, REJECTED) is tested, as well as the transitions that
  are not allowed, such as changing an accepted estimate.
- **Invariant checks.** After each scenario, `checkAllInvariants()` must
  return an empty list. One test corrupts a private field on purpose (using
  reflection) to show that the checker detects a broken invariant.

Counted by type, the suite has **36 positive, 32 negative and 9 boundary**
tests.

## 3. Test and seed data

`lhm.app.SeedData` creates the data used by the demonstration and by the
integration and system tests. The case study gives no prices, so every value is
example data (A1 assumption A5). Tests use a fixed clock (`TestData.FIXED_CLOCK`,
15 December 2026), so decision dates are the same on every run.

| Course | Client | Contact practitioner | Payer | Surcharge rates (consultation / operation / medicine) |
|---|---|---|---|---|
| TC-1001 | Amira Hassan (C-001) | Dr Sarah Collins (P-101) | Client | none |
| TC-1002 | James Whitfield (C-002) | Dr Omar Farouk (P-102) | Thames Health Insurance, POL-7781 | 10% / 15% / 5% |
| TC-1003 | Priya Nair (C-003) | Dr Sarah Collins (P-101) | Albion Medical Cover, POL-3304 | 8% / 20% / 0% |
| TC-1004 | Amira Hassan (C-001) | Dr Omar Farouk (P-102) | Client | none |

Expected values used in the tests, worked out by hand before the code was
run:

| Charge | Base amount | Self-pay | Thames | Albion |
|---|---|---|---|---|
| Consultation, 3 sessions x 120.00 | 360.00 | 360.00 | 396.00 | 388.80 |
| Consultation, 2 sessions x 150.00 | 300.00 | 300.00 | 330.00 | 324.00 |
| Operation, 2500.00 + 3 x 400.00 | 3700.00 | 3700.00 | 4255.00 | 4440.00 |
| Operation, 2500.00 + 2 x 400.00 | 3300.00 | 3300.00 | 3795.00 | 3960.00 |
| Operation, 1800.00 + 2 x 300.00 | 2400.00 | 2400.00 | 2760.00 | 2880.00 |
| Medicine, 30 x 2.50 | 75.00 | 75.00 | 78.75 | 75.00 |
| Medicine, 2 x 45.00 | 90.00 | 90.00 | 94.50 | 90.00 |

The two scenario totals that the system tests check are:

- TC-1001: 360.00 + 75.00 = **435.00**
- TC-1002, revision 1: 330.00 + 4255.00 + 94.50 = **4679.50**
- TC-1002, revision 2, with the operation replaced: 330.00 + 94.50 + 3795.00 = **4219.50**

## 4. Test-driven development (TDD)

TDD repeats a short cycle. First you write a test for the next small piece of
behaviour and watch it fail (red). Then you write just enough code to make it
pass (green). Finally you tidy the code while every test stays green
(refactor). The tests become an executable specification, and they give a
safety net for later changes.

This project is organised so that the cycle can be followed. The OCL
contracts in `OclConstraint` are the specification, and each test names the
constraint it checks.

To be accurate about how the work was done: the tests were written from the A1
design and the OCL specification alongside the code, at this stage. They were
not written strictly before each line of code. The report should describe the
approach in those terms and not claim a strict TDD process.

Two pieces of evidence show that the tests drive and protect the behaviour:

- The traceability test `OclCatalogueTest.everyConstraintIsImplementedInTheProductionCode`
  fails if a new OCL rule is added to the catalogue without being implemented.
  In practice it works as a red test that forces the implementation step.
- The fault-injection check in section 5 shows that the tests fail when the
  code is wrong, which is the "red" half of the cycle.

## 5. Checking the tests themselves (fault injection)

To check that the tests detect real defects, four faults were put into a copy
of the code one at a time, and the whole suite was run against each:

| Fault put into the code | Tests that failed |
|---|---|
| M1: the insurance surcharge is halved (`rate * 0.5`) | 6 of 77 |
| M2: a medicine quantity of 0 is accepted (`quantity >= 0`) | 1 of 77 |
| M3: an accepted estimate can be revised (`status != DRAFT` instead of `status == REJECTED`) | 1 of 77 |
| M4: the pricing policy of a charge in an estimate can be replaced (the `chargeNumber == 0` check removed) | 2 of 77 |

Every fault was detected. The original code was not changed.

## 6. How to run the tests

- **NetBeans:** right-click the project and choose **Test** (Alt+F6). The Test
  Results window lists every test. To run one class, right-click the test file
  and choose **Test File**.
- **Maven (command line):** `mvn test`
- **Without Maven:** run `./run-tests.sh` (macOS or Linux) or `run-tests.bat`
  (Windows). They compile with `javac` and run JUnit from the `lib` folder.

Each test is independent. A new system with fresh seed data is created in
`@Before`, so the tests can run in any order.

## 7. Test cases and results

### PricingPolicyTest (unit level, 13 tests)

| # | Test method | Type | OCL / rule checked | Result |
|---|---|---|---|---|
| T01 | `policyRejectsNegativeSurcharge` | Negative | INV17 | PASS |
| T02 | `surchargeRateNeedsACategory` | Negative | input validation | PASS |
| T03 | `insurancePricingNavigatesToItsPolicy` | Positive | INV18 | PASS |
| T04 | `selfPayRejectsNegativeBaseAmount` | Boundary | PRE17 | PASS |
| T05 | `surchargeRateDependsOnTreatmentType` | Positive | POST18 | PASS |
| T06 | `insuranceWithZeroRateBehavesLikeSelfPayBoundary` | Boundary | INV17, POST17 | PASS |
| T07 | `selfPayAcceptsZeroBaseAmountBoundary` | Boundary | PRE17, POST16 | PASS |
| T08 | `insurancePricingNeedsAPolicy` | Negative | INV18 | PASS |
| T09 | `insuranceRejectsNegativeBaseAmount` | Negative | PRE17 | PASS |
| T10 | `insuranceAddsTheSurchargeForEachCategory` | Positive | POST17 | PASS |
| T11 | `selfPayReturnsBaseAmountUnchanged` | Positive | POST16 | PASS |
| T12 | `selfPayRejectsMissingCategory` | Negative | PRE17 | PASS |
| T13 | `policyRejectsBlankPolicyNumberOrInsurer` | Negative | INV17 | PASS |

### TreatmentChargeTest (unit level, 17 tests)

| # | Test method | Type | OCL / rule checked | Result |
|---|---|---|---|---|
| T14 | `swappingTheImplementorChangesTheAmountButNotTheCharge` | Positive | POST15, POST16, POST17 | PASS |
| T15 | `newChargeHasNoNumberUntilItJoinsAnEstimate` | Boundary | PRE5 | PASS |
| T16 | `pricingPolicyIsFixedOnceTheChargeIsNumbered` | Negative | PRE16 | PASS |
| T17 | `blankOrMissingDescriptionIsRejected` | Negative | INV13 | PASS |
| T18 | `aNewPricingArrangementNeedsNoChangeToChargeClasses` | Positive | Bridge extensibility | PASS |
| T19 | `smallestValidValuesAreAccepted` | Boundary | INV14, INV15, INV16 | PASS |
| T20 | `chargeNumberCanBeAssignedOnlyOnce` | Negative | BR14 | PASS |
| T21 | `sameMessageGivesEachKindItsOwnAmount` | Positive | POST15, POST19 | PASS |
| T22 | `medicineBaseIsUnitPriceTimesQuantity` | Positive | POST19 | PASS |
| T23 | `zeroQuantitiesAreRejected` | Boundary | INV14, INV15, INV16 | PASS |
| T24 | `negativeFeesAreRejected` | Boundary | INV14, INV15, INV16 | PASS |
| T25 | `consultationBaseIsSessionFeeTimesSessions` | Positive | POST19 | PASS |
| T26 | `pricingPolicyCannotBeNull` | Negative | PRE16 | PASS |
| T27 | `eachSubclassReportsItsOwnCategory` | Positive | polymorphism | PASS |
| T28 | `operationBaseIsProcedureFeePlusPractitionerFees` | Positive | POST19 | PASS |
| T29 | `chargeCannotBePricedWithoutAPolicy` | Negative | PRE15 | PASS |
| T30 | `chargeNumbersStartAtOne` | Boundary | INV6 | PASS |

### CostEstimateTest (unit level, 14 tests)

| # | Test method | Type | OCL / rule checked | Result |
|---|---|---|---|---|
| T31 | `onlyARejectedEstimateCanBeReopened` | Negative | PRE14 | PASS |
| T32 | `newEstimateIsAnEmptyDraftAtRevisionOne` | Positive | POST1, INV9, INV11 | PASS |
| T33 | `reopenMakesARejectedEstimateTheNextRevision` | Positive | POST13, POST14 | PASS |
| T34 | `chargeWithoutPricingPolicyIsRefused` | Negative | PRE10 | PASS |
| T35 | `emptyEstimateCannotBeCalculated` | Negative | PRE12 | PASS |
| T36 | `acceptRecordsStatusAndDate` | Positive | POST12 | PASS |
| T37 | `unknownChargeCannotBeRemoved` | Negative | PRE11 | PASS |
| T38 | `invariantsHoldAfterEveryStep` | Positive | INV6 to INV12 | PASS |
| T39 | `totalIsTheSumOfTheChargeAmounts` | Positive | POST11 | PASS |
| T40 | `decisionNeedsACalculatedEstimateAndADate` | Negative | PRE13 | PASS |
| T41 | `singleChargeIsTheSmallestCalculableEstimate` | Boundary | PRE12, INV7 | PASS |
| T42 | `chargesAreNumberedInOrderAndNumbersAreNotReused` | Positive | INV6, POST9, POST10 | PASS |
| T43 | `acceptedEstimateCannotBeChanged` | Negative | PRE10, PRE11, PRE14 | PASS |
| T44 | `chargeListCannotBeChangedFromOutside` | Negative | BR14 (encapsulation) | PASS |

### CostEstimationSystemTest (integration level, 25 tests)

| # | Test method | Type | OCL / rule checked | Result |
|---|---|---|---|---|
| T45 | `calculatedEstimateCannotBeCalculatedOrChangedAgain` | Negative | PRE4 | PASS |
| T46 | `addChargeRefusesMissingOrReusedCharge` | Negative | PRE5 | PASS |
| T47 | `seededSystemSatisfiesAllInvariants` | Positive | all invariants | PASS |
| T48 | `calculateEstimateRefusesAnEmptyEstimate` | Negative | PRE7 | PASS |
| T49 | `rejectionRejectsTheEstimate` | Positive | POST6, POST13 | PASS |
| T50 | `agreementAcceptsTheEstimateOnTodaysDate` | Positive | POST6, INV10 | PASS |
| T51 | `invariantCheckerDetectsAChargePricedForTheWrongPayer` | Negative | INV12, INV12 (fault injected by reflection) | PASS |
| T52 | `removeChargeRemovesOnlyThatCharge` | Positive | POST4 | PASS |
| T53 | `getEstimateRefusesUnknownNumber` | Negative | PRE3 | PASS |
| T54 | `createEstimateLinksANewDraftToTheCourse` | Positive | POST1, POST8 | PASS |
| T55 | `calculateEstimateForInsuredCourseAddsSurchargesPerCategory` | Positive | POST5, POST17 | PASS |
| T56 | `decisionIsRefusedBeforeCalculationAndAfterADecision` | Negative | PRE8 | PASS |
| T57 | `addChargeGivesSelfPayPricingToAnUninsuredCourse` | Positive | POST2, POST3 | PASS |
| T58 | `addChargeRefusesUnknownEstimate` | Negative | PRE3 | PASS |
| T59 | `removeChargeRefusesUnknownChargeNumber` | Negative | PRE6 | PASS |
| T60 | `estimateNumbersAreUnique` | Positive | INV5 | PASS |
| T61 | `pricingCannotBeRewiredOnceTheChargeIsInAnEstimate` | Negative | PRE16, INV8, INV12 | PASS |
| T62 | `revisionReopensARejectedEstimateAndKeepsItsCharges` | Positive | POST7 | PASS |
| T63 | `onlyARejectedEstimateCanBeRevised` | Negative | PRE9 | PASS |
| T64 | `createEstimateRefusesUnknownCourse` | Negative | PRE1 | PASS |
| T65 | `differentInsurersGiveDifferentTotalsForTheSameItems` | Positive | POST17, POST18 | PASS |
| T66 | `addChargeGivesTheCoursePolicyToAnInsuredCourse` | Positive | POST3, INV12 | PASS |
| T67 | `calculateEstimateForSelfPayIsTheSumOfBaseAmounts` | Positive | POST5, POST16 | PASS |
| T68 | `createEstimateRefusesASecondEstimateForTheSameCourse` | Negative | PRE2 | PASS |
| T69 | `duplicateCourseNumberIsRefused` | Negative | INV4 | PASS |

### UseCaseScenarioTest (system level, 3 tests)

| # | Test method | Type | OCL / rule checked | Result |
|---|---|---|---|---|
| T70 | `rejectedEstimateIsRevisedAndThenAccepted` | Positive | BR6, BR8, BR11, BR12 | PASS |
| T71 | `happyDayScenarioSelfPay` | Positive | BR1 to BR11 | PASS |
| T72 | `everySeedCourseCanBeEstimated` | Positive | BR3, BR8 | PASS |

### OclCatalogueTest (unit, OCL mechanism level, 5 tests)

| # | Test method | Type | OCL / rule checked | Result |
|---|---|---|---|---|
| T73 | `everyConstraintIsImplementedInTheProductionCode` | Positive | traceability | PASS |
| T74 | `violationCarriesTheConstraint` | Positive | POST16, Contract | PASS |
| T75 | `contractRefusesAConstraintOfTheWrongKind` | Negative | INV13, Contract | PASS |
| T76 | `identifiersAndNamesAreUnique` | Positive | catalogue | PASS |
| T77 | `everyExpressionUsesTheKeywordOfItsKind` | Positive | catalogue | PASS |

## 8. Verification considerations and limitations

- **What was verified.** The code compiles for Java 11 without warnings. The
  demonstration (`lhm.app.Main`) runs and gives the totals in section 3. All
  77 tests pass. Four injected faults were caught. Every OCL statement except
  the four documented ones is used in the production code, and a test checks
  this.
- **Not verified here: NetBeans and Maven.** No internet connection was
  available to download JUnit and the Maven plugins on the build machine. The
  first time the project is opened in NetBeans, it downloads them
  automatically. Running **Test** there should give the same 77 passes. Take
  the screenshots for the report from that run.
- **Not verified here: the Windows `.bat` scripts.** They were written for
  Windows but not executed. The `.sh` scripts were executed.
- **No coverage measurement.** No code-coverage tool (such as JaCoCo) was run,
  so no coverage percentage is claimed. Coverage was planned by hand instead:
  every system operation, pre-condition and post-condition has at least one
  test. The state invariants INV1 to INV11 are checked after every scenario
  and are not broken one by one (section 7 and docs/OCL_Specification.md).
- **Money as `double`.** The A1 design uses `double`, so amounts are compared
  with a tolerance of 0.001 in the tests and 1e-6 in the contracts. A
  production system would use `BigDecimal` to avoid rounding errors. This
  belongs in the Task 4 maintenance discussion.
- **A weakness found and corrected.** `TreatmentCharge.setPricingPolicy()` is
  public (as in A1 Figure 4). In the first version, code outside the system
  class could therefore re-wire a charge that was already in an estimate and
  silently make its total wrong. The invariant checker detected this, but
  nothing prevented it. PRE16 now also requires `self.chargeNumber = 0`, and
  two tests (`pricingPolicyIsFixedOnceTheChargeIsNumbered` and
  `pricingCannotBeRewiredOnceTheChargeIsInAnEstimate`) check the correction.
