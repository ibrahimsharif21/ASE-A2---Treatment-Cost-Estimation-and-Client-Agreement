# OCL specification: Estimate Treatment Cost

Assignment 2, Task 2 (Object Constraint Language). This document covers the
business rules, the OCL statements (with pre- and post-conditions, navigation
and multiplicities) and the Java code that implements each statement.

The OCL text below is generated from `src/main/java/lhm/ocl/OclConstraint.java`.
That enum is the single source of the specification, so the document and the
code always say the same thing. Running `lhm.app.Main --ocl` prints the same
catalogue.

## 1. How the OCL is implemented

Java does not run OCL. There is no OCL engine in this project. Each OCL
statement was translated by hand into an equivalent Java boolean expression,
and that expression is checked while the program runs. This approach is
known as design by contract:

| OCL | Java in this project |
|---|---|
| `pre:` | `Contract.require(condition, OclConstraint.X)` at the start of the method. It throws `PreconditionViolationException`, and nothing is changed. |
| `post:` | `Contract.ensure(condition, OclConstraint.X)` at the end of the method. It throws `PostconditionViolationException`, which would mean a defect in the code. |
| `inv:` | `Contract.invariant(condition, OclConstraint.X)` in constructors and in `checkInvariants()`, which runs after every change. It throws `InvariantViolationException`. |
| `x@pre` | The value is copied into a local variable before the change, for example `int revisionAtPre = revisionNumber;`. |
| `result` | The method's return value, held in a local variable before `return`. |
| `self` | `this`. Navigation `self.course.insurancePolicy` becomes `course.getInsurancePolicy()`. |
| `->forAll(c \| ...)` / `->exists(c \| ...)` | `stream().allMatch(c -> ...)` / `anyMatch(...)`, or a `for` loop. |
| `->size()`, `->isEmpty()`, `->notEmpty()`, `->includes(x)` | `size()`, `isEmpty()`, `!isEmpty()`, `contains(x)`. For a single-valued role, `->notEmpty()` becomes `!= null`. |
| `->collect(c \| c.calculateAmount())->sum()`, `->iterate(...)` | `mapToDouble(TreatmentCharge::calculateAmount).sum()`, or a loop with an accumulator. |
| `->reject(c \| ...)`, `->including(x)` | `removeIf(...)` / `add(x)` on a copy of the `@pre` list. |
| `a implies b` | `!a \|\| b` |
| `oclIsTypeOf(T)`, `oclAsType(T)` | `getClass() == T.class`, a cast `(T)`. |
| `Real` equality | `Contract.sameAmount(a, b)`, a tolerance of 1e-6, because money is a `double` as in the A1 class diagram. |

Each exception carries the `OclConstraint` it violated. The unit tests
therefore check both that a wrong call is refused and that the right rule
refused it (see `src/test/java/lhm/ocl/Expect.java`). The whole system can
also be checked at any moment with `CostEstimationSystem.checkAllInvariants()`,
which returns every invariant that does not hold.

Four statements have no separate run-time check, and the reason for each is
documented below:

- **DEF1** is a definition used by the other statements.
- **INV2** is guaranteed by Java's single-valued reference type.
- **POST18 and POST19** are the method bodies themselves, so checking them at
  run time would only repeat the code. Unit tests with hand-calculated values
  verify them instead.

POST15 and POST17 are checked at run time in their independent weaker form
(`result >= baseAmount`), and unit tests check their exact formula.
`OclCatalogueTest.everyConstraintIsImplementedInTheProductionCode` fails if
any other statement is not used somewhere in the production code.

Where one constraint applies to several operations (for example PRE3), its
context line lists those operations. This is a shorthand to avoid repetition.
In strict OCL the constraint would be written once under the context of each
operation.

## 2. Business rules and constraints

| ID | Business rule | Source in A1 | OCL |
|---|---|---|---|
| BR1 | A treatment course has at most one cost estimate. A rejected estimate is revised, not replaced. | Table 10 (is costed by 0..1), step 1.1 | INV3, PRE2 |
| BR2 | A course has exactly one client and one contact practitioner. | Table 10 (undergoes, allocated to) | INV1 |
| BR3 | One payer per estimate: the client, or one insurance policy. Every charge is priced for that payer. | Assumption A1; section 5.2 | INV2, INV12, POST3 |
| BR4 | Courses, estimates and charges are uniquely numbered. | Identity (section 3.5) | INV4, INV5, INV6 |
| BR5 | Item details must be valid: fees not negative, at least one session, practitioner or unit, and a description. | Step 3.1 | INV13, INV14, INV15, INV16 |
| BR6 | Charges can only be added or removed while the estimate is a draft. An accepted estimate cannot be changed. | Table 11; assumption A6 | PRE4, PRE10, PRE11 |
| BR7 | An estimate needs at least one charge before it is calculated, and keeps at least one afterwards. | Step 5.1; constraint note in Figure 2 | PRE7, PRE12, INV7 |
| BR8 | The total is the sum of the charge amounts. Self-pay uses the base amount. Insurance adds the policy's surcharge for the treatment type. | Case study; Table 8 | INV8, POST5, POST11, POST15 to POST17, POST19 |
| BR9 | Surcharge rates are not negative and depend on the treatment type. | Case study; A5 | INV17, POST18 |
| BR10 | The client can only decide on a calculated estimate. | I3; Table 6, step 1.2 | PRE8, PRE13 |
| BR11 | A decision is recorded with its date, and the agreed cost does not change. | Table 6; Table 11 | INV10, POST6, POST12, POST13 |
| BR12 | Only a rejected estimate is revised. It becomes a draft at the next revision number with its charges kept and its total and decision date cleared. | Table 7; Table 11 | PRE9, PRE14, POST7, POST14, INV9, INV11 |
| BR13 | People and insurance policies are identified by a number and a name. | Table 9 | INV17, INV19 |
| BR14 | A charge belongs to exactly one estimate (composition). | Table 10 (contains) | PRE5, PRE10, INV6, POST2, POST4 |

## 3. Multiplicities and navigation

Role names follow the A1 class diagram (Figure 2, with Figure 4 for the Bridge).

| Association (A1) | Multiplicity | OCL | Java |
|---|---|---|---|
| manages: CostEstimationSystem to TreatmentCourse | 1 to 0..* | `self.courses->forAll(...)` (INV4, PRE1) | `Map<String, TreatmentCourse> courses` |
| undergoes: Client to TreatmentCourse | 1 to 0..* | `self.client->size() = 1` (INV1) | `final Client client`, never null |
| allocated to: Practitioner (contactPractitioner) to TreatmentCourse | 1 to 0..* | `self.contactPractitioner->size() = 1` (INV1) | `final Practitioner contactPractitioner` |
| is covered by: TreatmentCourse to InsurancePolicy | 0..* to 0..1 | `self.insurancePolicy->size() <= 1` (INV2) | `final InsurancePolicy insurancePolicy`, may be null |
| is costed by: TreatmentCourse to CostEstimate | 1 to 0..1 | `self.costEstimate->size() <= 1 and self.costEstimate->forAll(e \| e.course = self)` (INV3) | `CostEstimate costEstimate` set once; `final TreatmentCourse course` |
| contains (composition): CostEstimate to TreatmentCharge | 1 to 0..*, and 1..* once calculated | `self.charges->size() >= 1` when not DRAFT (INV7) | `private final List<TreatmentCharge> charges`, exposed read-only |
| is priced by (Bridge): TreatmentCharge to PricingPolicy | 0..* to 1 | `self.pricingPolicy->notEmpty()` (PRE15, PRE16) | `PricingPolicy pricingPolicy` |
| uses rates of: InsurancePricingPolicy to InsurancePolicy | 0..* to 1 | `self.insurancePolicy->size() = 1` (INV18) | `final InsurancePolicy insurancePolicy` |

The longest navigation is `self.courses.costEstimate` (DEF1, INV5, PRE3). It
goes from the system class to its courses and from each course to its
estimate. INV12 navigates in the other direction, from an estimate to its
course's insurance policy: `self.course.insurancePolicy`.

## 4. The specification

## Definition

### DEF1 estimate (definition)

```ocl
context CostEstimationSystem
def: estimate(n : String) : CostEstimate =
    self.courses.costEstimate->any(e | e.estimateNumber = n)
```

- **Business rule:** Finds the estimate with a given number among the estimates of all managed courses.
- **Purpose:** Lets the operation contracts say "the estimate with this number" once instead of repeating the navigation.
- **Java implementation:** `CostEstimationSystem.estimate(String)` (private). Navigates `courses.values()` then `course.getCostEstimate()` and returns the first match, which is what `->any(...)` means. Java constant: `OclConstraint.DEF_ESTIMATE`.
- **Verified by:** `CostEstimationSystemTest.createEstimateLinksANewDraftToTheCourse`


## Invariants

### INV1 mandatoryParticipants (invariant)

```ocl
context TreatmentCourse
inv mandatoryParticipants:
    self.courseNumber.size() > 0 and
    self.client->size() = 1 and self.contactPractitioner->size() = 1
```

- **Business rule:** A treatment course has a number, exactly one client and exactly one contact practitioner (multiplicity 1 on 'undergoes' and 'allocated to').
- **Purpose:** Without it, an estimate could exist with nobody to agree to it and no practitioner responsible for it.
- **Java implementation:** `TreatmentCourse` constructor refuses a blank number or a null client or practitioner; `TreatmentCourse.checkInvariants()` re-checks it. The fields are `final`, so the links can never be removed later. Java constant: `OclConstraint.INV_COURSE_PARTICIPANTS`.
- **Verified by:** `CostEstimationSystemTest.seededSystemSatisfiesAllInvariants`

### INV2 onePayer (invariant)

```ocl
context TreatmentCourse
inv onePayer:
    self.insurancePolicy->size() <= 1
```

- **Business rule:** A course is paid by the client or by at most one insurance policy (multiplicity 0..1, assumption A1).
- **Purpose:** Records multiplicity 0..1 formally. It is what makes "one payer per estimate" (A1) possible.
- **Java implementation:** Guaranteed by the Java type: `insurancePolicy` is a single reference, so it holds 0 (null) or 1 policy. No run-time check is needed. Java constant: `OclConstraint.INV_COURSE_ONE_PAYER`.
- **Verified by:** `(structural: guaranteed by the Java type, nothing to test at run time)`

### INV3 oneEstimateAtMost (invariant)

```ocl
context TreatmentCourse
inv oneEstimateAtMost:
    self.costEstimate->size() <= 1 and
    self.costEstimate->forAll(e | e.course = self)
```

- **Business rule:** A course has no estimate or exactly one (multiplicity 0..1), and that estimate points back to the course.
- **Purpose:** Stops a course having two competing estimates, and keeps the two ends of the association consistent.
- **Java implementation:** `costEstimate` is a single reference; package-private `TreatmentCourse.attachEstimate()` refuses a second estimate; `checkInvariants()` checks the back-link `getCourse() == this`. Java constant: `OclConstraint.INV_COURSE_ESTIMATE_LINK`.
- **Verified by:** `CostEstimationSystemTest.createEstimateLinksANewDraftToTheCourse`, `CostEstimationSystemTest.seededSystemSatisfiesAllInvariants`

### INV4 uniqueCourseNumbers (invariant)

```ocl
context CostEstimationSystem
inv uniqueCourseNumbers:
    self.courses->forAll(c1, c2 | c1 <> c2 implies c1.courseNumber <> c2.courseNumber)
```

- **Business rule:** No two managed treatment courses share a course number.
- **Purpose:** A course number must identify one course, or createEstimate could cost the wrong treatment.
- **Java implementation:** `courses` is a `Map` keyed by course number; `addTreatmentCourse()` refuses a duplicate; `checkAllInvariants()` checks each key matches its course. Java constant: `OclConstraint.INV_UNIQUE_COURSE_NUMBERS`.
- **Verified by:** `CostEstimationSystemTest.duplicateCourseNumberIsRefused`

### INV5 uniqueEstimateNumbers (invariant)

```ocl
context CostEstimationSystem
inv uniqueEstimateNumbers:
    self.courses.costEstimate->forAll(e1, e2 |
        e1 <> e2 implies e1.estimateNumber <> e2.estimateNumber)
```

- **Business rule:** Every estimate has its own estimate number, so it can be identified (identity).
- **Purpose:** Every later operation finds the estimate by its number, so the number must be unique (identity).
- **Java implementation:** `nextEstimateNumber()` generates EST-0001, EST-0002, ... in sequence; `checkAllInvariants()` detects duplicates with a `HashSet`. Java constant: `OclConstraint.INV_UNIQUE_ESTIMATE_NUMBERS`.
- **Verified by:** `CostEstimationSystemTest.estimateNumbersAreUnique`

### INV6 uniqueChargeNumbers (invariant)

```ocl
context CostEstimate
inv uniqueChargeNumbers:
    self.charges->forAll(c | c.chargeNumber >= 1) and
    self.charges->forAll(c1, c2 | c1 <> c2 implies c1.chargeNumber <> c2.chargeNumber)
```

- **Business rule:** Within an estimate every charge has its own positive charge number.
- **Purpose:** removeCharge identifies a charge by its number, so two charges must never share one.
- **Java implementation:** `CostEstimate.addCharge()` numbers charges from a counter (`lastChargeNumber`) that never goes back, so numbers are not reused after removal; `checkInvariants()` checks `allMatch(c -> number >= 1 && set.add(number))`. Java constant: `OclConstraint.INV_UNIQUE_CHARGE_NUMBERS`.
- **Verified by:** `CostEstimateTest.chargesAreNumberedInOrderAndNumbersAreNotReused`, `TreatmentChargeTest.chargeNumberCanBeAssignedOnlyOnce`

### INV7 chargesOnceCalculated (invariant)

```ocl
context CostEstimate
inv chargesOnceCalculated:
    self.status <> EstimateStatus::DRAFT implies self.charges->size() >= 1
```

- **Business rule:** A draft may be empty, but a calculated, accepted or rejected estimate has at least one charge (the constraint note in the A1 class diagram: multiplicity 1..* once calculated).
- **Purpose:** An estimate with no charges would show a total of zero to the client.
- **Java implementation:** `CostEstimate.checkInvariants()`: `draft || !charges.isEmpty()`. It can only hold because calculateTotal() requires a charge (PRE12) and removeCharge() is only allowed on a draft. Java constant: `OclConstraint.INV_CHARGES_ONCE_CALCULATED`.
- **Verified by:** `CostEstimateTest.invariantsHoldAfterEveryStep`

### INV8 totalMatchesCharges (invariant)

```ocl
context CostEstimate
inv totalMatchesCharges:
    self.status <> EstimateStatus::DRAFT implies
        self.totalCost = self.charges->collect(c | c.calculateAmount())->sum()
```

- **Business rule:** Once calculated, the total cost is the sum of the amounts of the charges, including any surcharge.
- **Purpose:** Guarantees that the cost the client agrees to is exactly what the charges add up to.
- **Java implementation:** `CostEstimate.checkInvariants()` compares `totalCost` with `charges.stream().mapToDouble(TreatmentCharge::calculateAmount).sum()` within a tolerance of 1e-6 (money is `double`, as in the A1 class diagram). Java constant: `OclConstraint.INV_TOTAL_MATCHES_CHARGES`.
- **Verified by:** `CostEstimateTest.invariantsHoldAfterEveryStep`, `UseCaseScenarioTest (all three)`

### INV9 draftTotalIsZero (invariant)

```ocl
context CostEstimate
inv draftTotalIsZero:
    self.status = EstimateStatus::DRAFT implies self.totalCost = 0
```

- **Business rule:** A draft has not been calculated, so it shows no total.
- **Purpose:** A draft shows no total, so an out-of-date total is never shown after a revision.
- **Java implementation:** `CostEstimate.checkInvariants()`: `!draft || totalCost == 0`; `reopen()` resets the total. Java constant: `OclConstraint.INV_DRAFT_TOTAL_ZERO`.
- **Verified by:** `CostEstimateTest.reopenMakesARejectedEstimateTheNextRevision`

### INV10 decisionDateOnlyWhenDecided (invariant)

```ocl
context CostEstimate
inv decisionDateOnlyWhenDecided:
    (self.status = EstimateStatus::ACCEPTED or self.status = EstimateStatus::REJECTED)
        = self.decisionDate->notEmpty()
```

- **Business rule:** The decision date is recorded exactly when the client has accepted or rejected the estimate.
- **Purpose:** The decision date is evidence of when the client agreed, so it must exist only for a decided estimate.
- **Java implementation:** `CostEstimate.checkInvariants()`: `decided == (decisionDate != null)`; `reopen()` clears the date. Java constant: `OclConstraint.INV_DECISION_DATE`.
- **Verified by:** `CostEstimateTest.reopenMakesARejectedEstimateTheNextRevision`, `CostEstimationSystemTest.agreementAcceptsTheEstimateOnTodaysDate`

### INV11 revisionNumberPositive (invariant)

```ocl
context CostEstimate
inv revisionNumberPositive:
    self.estimateNumber.size() > 0 and self.revisionNumber >= 1
```

- **Business rule:** Every estimate has a number and starts at revision 1; each revision adds one.
- **Purpose:** Revisions are counted, so the client and practitioner can tell which version was agreed.
- **Java implementation:** `revisionNumber` starts at 1 and is only changed by `reopen()` (`++`); `checkInvariants()` re-checks it. Java constant: `OclConstraint.INV_REVISION_NUMBER`.
- **Verified by:** `CostEstimateTest.newEstimateIsAnEmptyDraftAtRevisionOne`

### INV12 pricingMatchesPayer (invariant)

```ocl
context CostEstimate
inv pricingMatchesPayer:
    self.charges->forAll(c |
        if self.course.insurancePolicy->notEmpty()
        then c.pricingPolicy.oclIsTypeOf(InsurancePricingPolicy) and
             c.pricingPolicy.oclAsType(InsurancePricingPolicy).insurancePolicy
                 = self.course.insurancePolicy
        else c.pricingPolicy.oclIsTypeOf(SelfPayPricingPolicy)
        endif)
```

- **Business rule:** Every charge is priced for whoever pays: the course's insurance policy if it has one, otherwise self-pay (one payer per estimate, assumption A1; the Bridge implementor).
- **Purpose:** Ties the two hierarchies of the Bridge together correctly: an insured client must not be charged self-pay prices, or the reverse.
- **Java implementation:** `CostEstimate.checkInvariants()` → `isPricedForPayer()`: navigates `course.isInsured()` / `course.getInsurancePolicy()`; `oclIsTypeOf` becomes `getClass() == InsurancePricingPolicy.class`, and `oclAsType` becomes a cast. Java constant: `OclConstraint.INV_PRICING_MATCHES_PAYER`.
- **Verified by:** `CostEstimationSystemTest.invariantCheckerDetectsAChargePricedForTheWrongPayer`, `CostEstimationSystemTest.addChargeGivesTheCoursePolicyToAnInsuredCourse`

### INV13 hasDescription (invariant)

```ocl
context TreatmentCharge
inv hasDescription:
    self.description.size() > 0
```

- **Business rule:** Every charge says what it is for.
- **Purpose:** The client must be able to see what each charge is for.
- **Java implementation:** `TreatmentCharge` constructor (`Contract.hasText`); the field is `final`. Java constant: `OclConstraint.INV_CHARGE_DESCRIPTION`.
- **Verified by:** `OclCatalogueTest.contractRefusesAConstraintOfTheWrongKind`, `TreatmentChargeTest.blankOrMissingDescriptionIsRejected`

### INV14 validConsultation (invariant)

```ocl
context ConsultationCharge
inv validConsultation:
    self.sessionFee >= 0 and self.numberOfSessions >= 1
```

- **Business rule:** Fees are not negative and at least one session is charged (scenario alternate step 3.1).
- **Purpose:** Implements scenario step 3.1: invalid item details are refused.
- **Java implementation:** `ConsultationCharge` constructor; fields are `final`, so the object cannot be changed into an invalid state later. Java constant: `OclConstraint.INV_CONSULTATION_VALUES`.
- **Verified by:** `TreatmentChargeTest.negativeFeesAreRejected`, `TreatmentChargeTest.zeroQuantitiesAreRejected`

### INV15 validOperation (invariant)

```ocl
context OperationCharge
inv validOperation:
    self.procedureFee >= 0 and self.practitionerFee >= 0 and
    self.numberOfPractitioners >= 1
```

- **Business rule:** Fees are not negative and at least one practitioner performs the operation.
- **Purpose:** Implements step 3.1 for operations; at least one practitioner performs any operation.
- **Java implementation:** `OperationCharge` constructor; fields `final`. Java constant: `OclConstraint.INV_OPERATION_VALUES`.
- **Verified by:** `TreatmentChargeTest.negativeFeesAreRejected`, `TreatmentChargeTest.zeroQuantitiesAreRejected`

### INV16 validMedicine (invariant)

```ocl
context MedicineCharge
inv validMedicine:
    self.unitPrice >= 0 and self.quantity >= 1
```

- **Business rule:** The unit price is not negative and the quantity is above zero (scenario alternate step 3.1).
- **Purpose:** Implements step 3.1, for example "a quantity of zero" in the A1 scenario.
- **Java implementation:** `MedicineCharge` constructor; fields `final`. Java constant: `OclConstraint.INV_MEDICINE_VALUES`.
- **Verified by:** `TreatmentChargeTest.negativeFeesAreRejected`, `TreatmentChargeTest.zeroQuantitiesAreRejected`

### INV17 validPolicy (invariant)

```ocl
context InsurancePolicy
inv validPolicy:
    self.policyNumber.size() > 0 and self.insurerName.size() > 0 and
    self.consultationSurcharge >= 0 and self.operationSurcharge >= 0 and
    self.medicineSurcharge >= 0
```

- **Business rule:** A policy is identified and its surcharge rates are not negative (a rate of 0.10 means 10%).
- **Purpose:** A negative rate would turn a surcharge into a discount. Immutability also protects INV8.
- **Java implementation:** `InsurancePolicy` constructor; the class is immutable (`final` class and fields, no setters). Java constant: `OclConstraint.INV_INSURANCE_POLICY_VALUES`.
- **Verified by:** `PricingPolicyTest.policyRejectsBlankPolicyNumberOrInsurer`, `PricingPolicyTest.policyRejectsNegativeSurcharge`

### INV18 pricedFromPolicy (invariant)

```ocl
context InsurancePricingPolicy
inv pricedFromPolicy:
    self.insurancePolicy->size() = 1
```

- **Business rule:** Insurance pricing always reads its rates from exactly one insurance policy ('uses rates of', multiplicity 1).
- **Purpose:** Insurance pricing without a policy would have no rates to apply.
- **Java implementation:** `InsurancePricingPolicy` constructor; the field is `final`. Java constant: `OclConstraint.INV_INSURANCE_PRICING_HAS_POLICY`.
- **Verified by:** `PricingPolicyTest.insurancePricingNeedsAPolicy`

### INV19 hasIdentity (invariant)

```ocl
context Client inv hasIdentity:
    self.clientNumber.size() > 0 and self.name.size() > 0
context Practitioner inv hasIdentity:
    self.staffNumber.size() > 0 and self.name.size() > 0
```

- **Business rule:** Clients and practitioners are identified by a number and have a name.
- **Purpose:** Every person in the use case can be identified.
- **Java implementation:** `Client` and `Practitioner` constructors; both classes are immutable. Java constant: `OclConstraint.INV_PERSON_IDENTITY`.
- **Verified by:** the run-time check on every call; exercised by all scenario tests


## Contracts of the system operations (CostEstimationInterface, A1 Table 11)

### PRE1 courseExists (precondition)

```ocl
context CostEstimationSystem::createEstimate(courseNumber : String) : String
pre courseExists:
    self.courses->exists(c | c.courseNumber = courseNumber)
```

- **Business rule:** An estimate can only be created for a known treatment course (alternate step 1.1).
- **Purpose:** Alternate step 1.1: unknown course.
- **Java implementation:** `CostEstimationSystem.createEstimate()`: `Contract.require(findCourse(n) != null, ...)`. `exists` over a map becomes a key lookup. Java constant: `OclConstraint.PRE_COURSE_EXISTS`.
- **Verified by:** `CostEstimationSystemTest.createEstimateRefusesUnknownCourse`

### PRE2 noEstimateYet (precondition)

```ocl
context CostEstimationSystem::createEstimate(courseNumber : String) : String
pre noEstimateYet:
    self.courses->select(c | c.courseNumber = courseNumber)
        ->forAll(c | c.costEstimate->isEmpty())
```

- **Business rule:** A course is costed once; a rejected estimate is revised, not replaced (alternate step 1.1).
- **Purpose:** Alternate step 1.1: the course already has an estimate.
- **Java implementation:** `createEstimate()`: `course.getCostEstimate() == null`. Java constant: `OclConstraint.PRE_NO_ESTIMATE_YET`.
- **Verified by:** `CostEstimationSystemTest.createEstimateRefusesASecondEstimateForTheSameCourse`

### POST1 newDraftEstimate (postcondition)

```ocl
context CostEstimationSystem::createEstimate(courseNumber : String) : String
post newDraftEstimate:
    let e : CostEstimate = self.estimate(result) in
    e.course.courseNumber = courseNumber and e.status = EstimateStatus::DRAFT and
    e.revisionNumber = 1 and e.totalCost = 0 and e.charges->isEmpty()
```

- **Business rule:** A new, empty draft estimate at revision 1 is linked to the course and its number is returned.
- **Purpose:** States what the caller gets back from step 1-2.
- **Java implementation:** `createEstimate()` checks status, revision, total and empty charge list on the new estimate with `Contract.ensure`. Java constant: `OclConstraint.POST_NEW_DRAFT_ESTIMATE`.
- **Verified by:** `CostEstimationSystemTest.createEstimateLinksANewDraftToTheCourse`

### PRE3 estimateExists (precondition)

```ocl
context CostEstimationSystem::addCharge, removeCharge, calculateEstimate, recordClientDecision, reviseEstimate, getEstimate (estimateNumber : String, ...)
pre estimateExists:
    self.courses.costEstimate->exists(e | e.estimateNumber = estimateNumber)
```

- **Business rule:** Every operation on an estimate needs an estimate with that number.
- **Purpose:** One shared guard instead of six copies; a null or unknown number is refused.
- **Java implementation:** Private `requireEstimate()`, called first by the six operations that take an estimate number. Java constant: `OclConstraint.PRE_ESTIMATE_EXISTS`.
- **Verified by:** `CostEstimationSystemTest.addChargeRefusesUnknownEstimate`, `CostEstimationSystemTest.getEstimateRefusesUnknownNumber`

### PRE4 estimateIsDraft (precondition)

```ocl
context CostEstimationSystem::addCharge, removeCharge, calculateEstimate (estimateNumber : String, ...)
pre estimateIsDraft:
    self.estimate(estimateNumber).status = EstimateStatus::DRAFT
```

- **Business rule:** Charges can only be changed, and the total only calculated, while the estimate is a draft; an accepted estimate cannot be changed (assumption A6).
- **Purpose:** Implements A6: once calculated or accepted, an estimate cannot be edited.
- **Java implementation:** `addCharge()`, `removeCharge()`, `calculateEstimate()` of the system class. Java constant: `OclConstraint.PRE_ESTIMATE_IS_DRAFT`.
- **Verified by:** `CostEstimationSystemTest.calculatedEstimateCannotBeCalculatedOrChangedAgain`

### PRE5 newCharge (precondition)

```ocl
context CostEstimationSystem::addCharge(estimateNumber : String, charge : TreatmentCharge)
pre newCharge:
    charge->notEmpty() and charge.chargeNumber = 0
```

- **Business rule:** A charge is given, and it does not already belong to an estimate (composition: one owner).
- **Purpose:** Composition: a charge belongs to one estimate only.
- **Java implementation:** `addCharge()`: `charge != null && charge.getChargeNumber() == 0`. Java constant: `OclConstraint.PRE_NEW_CHARGE`.
- **Verified by:** `CostEstimationSystemTest.addChargeRefusesMissingOrReusedCharge`

### POST2 chargeAdded (postcondition)

```ocl
context CostEstimationSystem::addCharge(estimateNumber : String, charge : TreatmentCharge)
post chargeAdded:
    let e : CostEstimate = self.estimate(estimateNumber) in
    e.charges = e.charges@pre->including(charge) and
    e.charges@pre->forAll(c | c.chargeNumber < charge.chargeNumber)
```

- **Business rule:** The charge is now part of the estimate and has the next charge number (A1 Table 11).
- **Purpose:** `@pre` is implemented by copying the value into a local variable before the operation.
- **Java implementation:** `addCharge()` copies the list before the change (`charges@pre`), adds the charge to the copy and checks the new list equals it; checks all earlier numbers are smaller. Java constant: `OclConstraint.POST_CHARGE_ADDED`.
- **Verified by:** `CostEstimationSystemTest.addChargeGivesSelfPayPricingToAnUninsuredCourse`, `CostEstimateTest.chargesAreNumberedInOrderAndNumbersAreNotReused`

### POST3 pricingForPayer (postcondition)

```ocl
context CostEstimationSystem::addCharge(estimateNumber : String, charge : TreatmentCharge)
post pricingForPayer:
    if self.estimate(estimateNumber).course.insurancePolicy->notEmpty()
    then charge.pricingPolicy.oclIsTypeOf(InsurancePricingPolicy)
    else charge.pricingPolicy.oclIsTypeOf(SelfPayPricingPolicy)
    endif
```

- **Business rule:** The system selects the pricing policy for the payer of the course (A1 section 5.2, change 4).
- **Purpose:** Documents where the Bridge is wired: the system selects the ConcreteImplementor.
- **Java implementation:** `addCharge()`: `charge.getPricingPolicy().getClass() == expected`. The policy is chosen in `selectPricingPolicy()`. Java constant: `OclConstraint.POST_PRICING_FOR_PAYER`.
- **Verified by:** `CostEstimationSystemTest.addChargeGivesSelfPayPricingToAnUninsuredCourse`, `CostEstimationSystemTest.addChargeGivesTheCoursePolicyToAnInsuredCourse`

### PRE6 chargeExists (precondition)

```ocl
context CostEstimationSystem::removeCharge(estimateNumber : String, chargeNumber : Integer)
pre chargeExists:
    self.estimate(estimateNumber).charges->exists(c | c.chargeNumber = chargeNumber)
```

- **Business rule:** Only a charge that is in the estimate can be removed.
- **Purpose:** Revise Cost Estimate step 3: only existing charges are removed.
- **Java implementation:** `removeCharge()`: `e.findCharge(chargeNumber) != null`. Java constant: `OclConstraint.PRE_CHARGE_EXISTS`.
- **Verified by:** `CostEstimationSystemTest.removeChargeRefusesUnknownChargeNumber`

### POST4 chargeRemoved (postcondition)

```ocl
context CostEstimationSystem::removeCharge(estimateNumber : String, chargeNumber : Integer)
post chargeRemoved:
    let e : CostEstimate = self.estimate(estimateNumber) in
    e.charges = e.charges@pre->reject(c | c.chargeNumber = chargeNumber)
```

- **Business rule:** Exactly that charge is removed and the others are kept.
- **Purpose:** Only that charge goes; the order of the others is kept.
- **Java implementation:** `removeCharge()`: copies `charges@pre`, applies `removeIf` (the Java form of `reject`) and compares. Java constant: `OclConstraint.POST_CHARGE_REMOVED`.
- **Verified by:** `CostEstimationSystemTest.removeChargeRemovesOnlyThatCharge`

### PRE7 hasCharges (precondition)

```ocl
context CostEstimationSystem::calculateEstimate(estimateNumber : String) : Real
pre hasCharges:
    self.estimate(estimateNumber).charges->notEmpty()
```

- **Business rule:** An estimate needs at least one charge before it can be calculated (alternate step 5.1).
- **Purpose:** Alternate step 5.1: no treatment item entered.
- **Java implementation:** `calculateEstimate()`: `!e.getCharges().isEmpty()`. Java constant: `OclConstraint.PRE_HAS_CHARGES`.
- **Verified by:** `CostEstimationSystemTest.calculateEstimateRefusesAnEmptyEstimate`

### POST5 totalCalculated (postcondition)

```ocl
context CostEstimationSystem::calculateEstimate(estimateNumber : String) : Real
post totalCalculated:
    let e : CostEstimate = self.estimate(estimateNumber) in
    result = e.charges->iterate(c : TreatmentCharge; total : Real = 0 |
                 total + c.calculateAmount()) and
    e.totalCost = result and e.status = EstimateStatus::CALCULATED
```

- **Business rule:** The total is the sum of the charge amounts, it is stored, and the estimate is calculated.
- **Purpose:** The included use case Calculate Treatment Charges, stated as a result.
- **Java implementation:** `calculateEstimate()` recomputes the total with a loop that mirrors `iterate(c; total = 0 | total + c.calculateAmount())` and compares. Java constant: `OclConstraint.POST_TOTAL_CALCULATED`.
- **Verified by:** `CostEstimationSystemTest.calculateEstimateForSelfPayIsTheSumOfBaseAmounts`, `CostEstimationSystemTest.calculateEstimateForInsuredCourseAddsSurchargesPerCategory`, `CostEstimationSystemTest.differentInsurersGiveDifferentTotalsForTheSameItems`

### PRE8 estimateIsCalculated (precondition)

```ocl
context CostEstimationSystem::recordClientDecision(estimateNumber : String, agreed : Boolean)
pre estimateIsCalculated:
    self.estimate(estimateNumber).status = EstimateStatus::CALCULATED
```

- **Business rule:** The client can only decide on a calculated estimate (inferred rule I3, alternate step 1.2).
- **Purpose:** Alternate step 1.2 of Record Client Decision; rule I3.
- **Java implementation:** `recordClientDecision()`: `e.getStatus() == CALCULATED`. Java constant: `OclConstraint.PRE_ESTIMATE_IS_CALCULATED`.
- **Verified by:** `CostEstimationSystemTest.decisionIsRefusedBeforeCalculationAndAfterADecision`

### POST6 decisionRecorded (postcondition)

```ocl
context CostEstimationSystem::recordClientDecision(estimateNumber : String, agreed : Boolean)
post decisionRecorded:
    let e : CostEstimate = self.estimate(estimateNumber) in
    (if agreed then e.status = EstimateStatus::ACCEPTED
     else e.status = EstimateStatus::REJECTED endif) and
    e.decisionDate->notEmpty() and e.totalCost = e.totalCost@pre
```

- **Business rule:** The estimate is accepted or rejected, the decision date is recorded and the agreed cost is unchanged.
- **Purpose:** The client agrees to a fixed amount.
- **Java implementation:** `recordClientDecision()` keeps `totalCost@pre` and checks status, date and unchanged total. The date comes from the injected `Clock`. Java constant: `OclConstraint.POST_DECISION_RECORDED`.
- **Verified by:** `CostEstimationSystemTest.agreementAcceptsTheEstimateOnTodaysDate`, `CostEstimationSystemTest.rejectionRejectsTheEstimate`

### PRE9 estimateIsRejected (precondition)

```ocl
context CostEstimationSystem::reviseEstimate(estimateNumber : String)
pre estimateIsRejected:
    self.estimate(estimateNumber).status = EstimateStatus::REJECTED
```

- **Business rule:** Only a rejected estimate is revised (extend condition {client rejects the estimate}).
- **Purpose:** The extend condition {client rejects the estimate} from the A1 use case diagram.
- **Java implementation:** `reviseEstimate()`: `e.getStatus() == REJECTED`. Java constant: `OclConstraint.PRE_ESTIMATE_IS_REJECTED`.
- **Verified by:** `CostEstimationSystemTest.onlyARejectedEstimateCanBeRevised`

### POST7 estimateReopened (postcondition)

```ocl
context CostEstimationSystem::reviseEstimate(estimateNumber : String)
post estimateReopened:
    let e : CostEstimate = self.estimate(estimateNumber) in
    e.status = EstimateStatus::DRAFT and
    e.revisionNumber = e.revisionNumber@pre + 1 and
    e.totalCost = 0 and e.decisionDate->isEmpty() and e.charges = e.charges@pre
```

- **Business rule:** The estimate becomes a draft again with the next revision number; its charges are kept (A1 Table 11).
- **Purpose:** Revise Cost Estimate step 2: reopen as a draft, keep the charges.
- **Java implementation:** `reviseEstimate()` keeps `revisionNumber@pre` and `charges@pre` and checks every part. Java constant: `OclConstraint.POST_ESTIMATE_REOPENED`.
- **Verified by:** `CostEstimationSystemTest.revisionReopensARejectedEstimateAndKeepsItsCharges`

### POST8 estimateReturned (postcondition)

```ocl
context CostEstimationSystem::getEstimate(estimateNumber : String) : CostEstimate
post estimateReturned:
    result = self.estimate(estimateNumber)
```

- **Business rule:** A query: the estimate is returned and nothing is changed.
- **Purpose:** A query must not have side effects.
- **Java implementation:** `getEstimate()`: `result == estimate(estimateNumber)`; the method changes nothing. Java constant: `OclConstraint.POST_ESTIMATE_RETURNED`.
- **Verified by:** `CostEstimationSystemTest.createEstimateLinksANewDraftToTheCourse`


## Contracts of the domain-class operations

### PRE10 addToDraft (precondition)

```ocl
context CostEstimate::addCharge(charge : TreatmentCharge)
pre addToDraft:
    self.status = EstimateStatus::DRAFT and charge->notEmpty() and
    charge.chargeNumber = 0 and charge.pricingPolicy->notEmpty()
```

- **Business rule:** Only a draft accepts charges, and each new charge must already know how it is priced.
- **Purpose:** The estimate protects itself even if called directly, not only through the system class.
- **Java implementation:** `CostEstimate.addCharge()`. Java constant: `OclConstraint.PRE_ADD_TO_DRAFT`.
- **Verified by:** `CostEstimateTest.acceptedEstimateCannotBeChanged`, `CostEstimateTest.chargeWithoutPricingPolicyIsRefused`

### POST9 addedToEstimate (postcondition)

```ocl
context CostEstimate::addCharge(charge : TreatmentCharge)
post addedToEstimate:
    self.charges->size() = self.charges@pre->size() + 1 and
    self.charges->includes(charge)
```

- **Business rule:** The estimate holds one more charge, the one that was added.
- **Java implementation:** `CostEstimate.addCharge()`: size before and after, `contains`. Java constant: `OclConstraint.POST_ADDED_TO_ESTIMATE`.
- **Verified by:** `CostEstimateTest.chargesAreNumberedInOrderAndNumbersAreNotReused`

### PRE11 removeFromDraft (precondition)

```ocl
context CostEstimate::removeCharge(chargeNumber : Integer)
pre removeFromDraft:
    self.status = EstimateStatus::DRAFT and
    self.charges->exists(c | c.chargeNumber = chargeNumber)
```

- **Business rule:** Only an existing charge of a draft can be removed.
- **Java implementation:** `CostEstimate.removeCharge()`. Java constant: `OclConstraint.PRE_REMOVE_FROM_DRAFT`.
- **Verified by:** `CostEstimateTest.acceptedEstimateCannotBeChanged`, `CostEstimateTest.unknownChargeCannotBeRemoved`

### POST10 removedFromEstimate (postcondition)

```ocl
context CostEstimate::removeCharge(chargeNumber : Integer)
post removedFromEstimate:
    self.charges->size() = self.charges@pre->size() - 1 and
    not self.charges->exists(c | c.chargeNumber = chargeNumber)
```

- **Business rule:** The estimate holds one charge fewer, and the removed charge is gone (composition: it is deleted).
- **Java implementation:** `CostEstimate.removeCharge()`. Java constant: `OclConstraint.POST_REMOVED_FROM_ESTIMATE`.
- **Verified by:** `CostEstimateTest.chargesAreNumberedInOrderAndNumbersAreNotReused`

### PRE12 calculableDraft (precondition)

```ocl
context CostEstimate::calculateTotal() : Real
pre calculableDraft:
    self.status = EstimateStatus::DRAFT and self.charges->notEmpty()
```

- **Business rule:** Only a draft with at least one charge can be calculated.
- **Java implementation:** `CostEstimate.calculateTotal()`. Java constant: `OclConstraint.PRE_CALCULATE_TOTAL`.
- **Verified by:** `CostEstimateTest.emptyEstimateCannotBeCalculated`

### POST11 totalOfCharges (postcondition)

```ocl
context CostEstimate::calculateTotal() : Real
post totalOfCharges:
    result = self.charges->collect(c | c.calculateAmount())->sum() and
    self.totalCost = result and self.status = EstimateStatus::CALCULATED
```

- **Business rule:** The total is the sum of the amounts of the charges (polymorphic message calculateAmount()).
- **Purpose:** Polymorphism: the same message to every charge.
- **Java implementation:** `CostEstimate.calculateTotal()` sums with a `for` loop and checks the result with an independent stream sum (`collect(...)->sum()`). Java constant: `OclConstraint.POST_CALCULATE_TOTAL`.
- **Verified by:** `CostEstimateTest.totalIsTheSumOfTheChargeAmounts`, `CostEstimateTest.singleChargeIsTheSmallestCalculableEstimate`

### PRE13 decideOnCalculated (precondition)

```ocl
context CostEstimate::accept(decisionDate : Date), CostEstimate::reject(decisionDate : Date)
pre decideOnCalculated:
    self.status = EstimateStatus::CALCULATED and decisionDate->notEmpty()
```

- **Business rule:** A decision is made on a calculated estimate, on a known date.
- **Java implementation:** `CostEstimate.accept()` and `reject()`. Java constant: `OclConstraint.PRE_DECIDE`.
- **Verified by:** `CostEstimateTest.decisionNeedsACalculatedEstimateAndADate`

### POST12 accepted (postcondition)

```ocl
context CostEstimate::accept(decisionDate : Date)
post accepted:
    self.status = EstimateStatus::ACCEPTED and self.decisionDate = decisionDate
```

- **Business rule:** The client's agreement and its date are recorded.
- **Java implementation:** `CostEstimate.accept()`. Java constant: `OclConstraint.POST_ACCEPTED`.
- **Verified by:** `CostEstimateTest.acceptRecordsStatusAndDate`

### POST13 rejected (postcondition)

```ocl
context CostEstimate::reject(decisionDate : Date)
post rejected:
    self.status = EstimateStatus::REJECTED and self.decisionDate = decisionDate
```

- **Business rule:** The client's rejection and its date are recorded.
- **Java implementation:** `CostEstimate.reject()`. Java constant: `OclConstraint.POST_REJECTED`.
- **Verified by:** `CostEstimationSystemTest.rejectionRejectsTheEstimate`

### PRE14 reopenRejected (precondition)

```ocl
context CostEstimate::reopen()
pre reopenRejected:
    self.status = EstimateStatus::REJECTED
```

- **Business rule:** Only a rejected estimate can be reopened for revision.
- **Java implementation:** `CostEstimate.reopen()`. Java constant: `OclConstraint.PRE_REOPEN`.
- **Verified by:** `CostEstimateTest.acceptedEstimateCannotBeChanged`, `CostEstimateTest.onlyARejectedEstimateCanBeReopened`

### POST14 reopened (postcondition)

```ocl
context CostEstimate::reopen()
post reopened:
    self.status = EstimateStatus::DRAFT and
    self.revisionNumber = self.revisionNumber@pre + 1 and
    self.totalCost = 0 and self.decisionDate->isEmpty()
```

- **Business rule:** The estimate is a draft again with the next revision number.
- **Java implementation:** `CostEstimate.reopen()` keeps `revisionNumber@pre`. Java constant: `OclConstraint.POST_REOPENED`.
- **Verified by:** `CostEstimateTest.reopenMakesARejectedEstimateTheNextRevision`

### PRE15 hasPricingPolicy (precondition)

```ocl
context TreatmentCharge::calculateAmount() : Real
pre hasPricingPolicy:
    self.pricingPolicy->notEmpty()
```

- **Business rule:** A charge can only be priced once it is linked to a pricing policy (Bridge: abstraction to implementor).
- **Purpose:** The abstraction cannot work without an implementor.
- **Java implementation:** `TreatmentCharge.calculateAmount()`. Java constant: `OclConstraint.PRE_PRICING_POLICY_SET`.
- **Verified by:** `TreatmentChargeTest.chargeCannotBePricedWithoutAPolicy`

### POST15 amountPriced (postcondition)

```ocl
context TreatmentCharge::calculateAmount() : Real
post amountPriced:
    result = self.pricingPolicy.applyPricing(self.calculateBaseAmount(), self.getCategory())
    and result >= self.calculateBaseAmount()
```

- **Business rule:** The amount is the base amount priced by the implementor; pricing never reduces the base amount.
- **Purpose:** Run-time checking of `result = <the method body>` would only repeat the code, so the weaker independent condition is checked and tests check the exact value.
- **Java implementation:** `TreatmentCharge.calculateAmount()` checks the independent part `result >= base`; the exact formula is checked by unit tests. Java constant: `OclConstraint.POST_AMOUNT_PRICED`.
- **Verified by:** `TreatmentChargeTest.swappingTheImplementorChangesTheAmountButNotTheCharge`, `TreatmentChargeTest.sameMessageGivesEachKindItsOwnAmount`

### PRE16 policyFixedOnceAdded (precondition)

```ocl
context TreatmentCharge::setPricingPolicy(policy : PricingPolicy)
pre policyFixedOnceAdded:
    policy->notEmpty() and self.chargeNumber = 0
```

- **Business rule:** A charge is linked to a real pricing policy ('is priced by', multiplicity 1), and the link is fixed once the charge belongs to an estimate, so a priced amount cannot change behind the estimate's back (protects INV8 and INV12).
- **Purpose:** Before the correction, code outside the system class could re-wire a charge that was already in an estimate and silently make an agreed total wrong. INV12 detected this, but nothing prevented it.
- **Java implementation:** `TreatmentCharge.setPricingPolicy()`: `policy != null && chargeNumber == 0`. The second part was added during the A2 evaluation (corrective change). Java constant: `OclConstraint.PRE_SET_PRICING_POLICY`.
- **Verified by:** `CostEstimationSystemTest.pricingCannotBeRewiredOnceTheChargeIsInAnEstimate`, `TreatmentChargeTest.pricingPolicyCannotBeNull`, `TreatmentChargeTest.pricingPolicyIsFixedOnceTheChargeIsNumbered`

### PRE17 validBaseAmount (precondition)

```ocl
context PricingPolicy::applyPricing(baseAmount : Real, category : ChargeCategory) : Real
pre validBaseAmount:
    baseAmount >= 0 and category->notEmpty()
```

- **Business rule:** Pricing is applied to a non-negative base amount of a known category.
- **Java implementation:** `SelfPayPricingPolicy.applyPricing()` and `InsurancePricingPolicy.applyPricing()`. Declared once on the interface because both implementors share it (Liskov substitution: an implementation must not strengthen it). Java constant: `OclConstraint.PRE_APPLY_PRICING`.
- **Verified by:** `PricingPolicyTest.insuranceRejectsNegativeBaseAmount`, `PricingPolicyTest.selfPayRejectsMissingCategory`, `PricingPolicyTest.selfPayRejectsNegativeBaseAmount`

### POST16 selfPayPrice (postcondition)

```ocl
context SelfPayPricingPolicy::applyPricing(baseAmount : Real, category : ChargeCategory) : Real
post selfPayPrice:
    result = baseAmount
```

- **Business rule:** When the client pays, the base amount stands (A1 Table 8, step 3).
- **Java implementation:** `SelfPayPricingPolicy.applyPricing()`. Java constant: `OclConstraint.POST_SELF_PAY_PRICING`.
- **Verified by:** `PricingPolicyTest.selfPayReturnsBaseAmountUnchanged`, `PricingPolicyTest.selfPayAcceptsZeroBaseAmountBoundary`, `OclCatalogueTest.violationCarriesTheConstraint`

### POST17 insurancePrice (postcondition)

```ocl
context InsurancePricingPolicy::applyPricing(baseAmount : Real, category : ChargeCategory) : Real
post insurancePrice:
    result = baseAmount * (1 + self.insurancePolicy.getSurchargeRate(category))
```

- **Business rule:** An insurance policy adds the surcharge it sets for that type of treatment (case study; A1 Table 8, 3.1).
- **Java implementation:** `InsurancePricingPolicy.applyPricing()` checks `result >= baseAmount` at run time; unit tests check the exact formula. Java constant: `OclConstraint.POST_INSURANCE_PRICING`.
- **Verified by:** `PricingPolicyTest.insuranceAddsTheSurchargeForEachCategory`, `PricingPolicyTest.insuranceWithZeroRateBehavesLikeSelfPayBoundary`

### POST18 rateForCategory (postcondition)

```ocl
context InsurancePolicy::getSurchargeRate(category : ChargeCategory) : Real
post rateForCategory:
    result = if category = ChargeCategory::CONSULTATION then self.consultationSurcharge
             else if category = ChargeCategory::OPERATION then self.operationSurcharge
             else self.medicineSurcharge endif endif
```

- **Business rule:** Surcharges depend on the treatment type (case study: surcharges depend on treatment types and medicines).
- **Java implementation:** `InsurancePolicy.getSurchargeRate()` is a `switch` on the category that is this expression written in Java. No run-time check (it would repeat the code); verified by unit test. Java constant: `OclConstraint.POST_SURCHARGE_RATE`.
- **Verified by:** `PricingPolicyTest.surchargeRateDependsOnTreatmentType`

### POST19 baseAmount (postcondition)

```ocl
context ConsultationCharge::calculateBaseAmount() : Real
post: result = self.sessionFee * self.numberOfSessions
context OperationCharge::calculateBaseAmount() : Real
post: result = self.procedureFee + self.practitionerFee * self.numberOfPractitioners
context MedicineCharge::calculateBaseAmount() : Real
post: result = self.unitPrice * self.quantity
```

- **Business rule:** Each kind of charge works out its base amount in its own way (polymorphism, A1 section 3.5).
- **Java implementation:** `calculateBaseAmount()` in each subclass is the formula itself. No run-time check; verified by unit tests with hand-calculated values. Java constant: `OclConstraint.POST_BASE_AMOUNT`.
- **Verified by:** `TreatmentChargeTest.consultationBaseIsSessionFeeTimesSessions`, `TreatmentChargeTest.operationBaseIsProcedureFeePlusPractitionerFees`, `TreatmentChargeTest.medicineBaseIsUnitPriceTimesQuantity`, `TreatmentChargeTest.smallestValidValuesAreAccepted`
