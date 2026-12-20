# LHM Cost Estimation: Assignment 2 implementation

This project is the Java implementation of the use case **Estimate Treatment Cost**
for the LH Medical (LHM) case study, built from the design submitted in
Assignment 1. It covers Applied Software Engineering (CP6UA19O), Assignment 2:

- Task 1, Implementation
- Task 2, OCL
- Task 3, Unit tests

A GUI is not required by the brief, so the program is a console demonstration.

| Document | Contents |
|---|---|
| `README.md` (this file) | How to open, run and test the project, and how it meets the A2 tasks |
| `docs/OCL_Specification.md` | Business rules, all 56 OCL statements, and the Java code and tests for each |
| `docs/Testing.md` | Test strategy, test data, TDD, and the genuine results of all 77 tests |
| `docs/Demo_Output.txt`, `docs/Test_Run_Output.txt` | Console output of the demonstration and of the test run, captured on the build machine |

## 1. Requirements

- **JDK 11 or newer.** Tested with OpenJDK 21, and compiled with `--release 11`.
- **Apache NetBeans** (any recent version) with its bundled Maven.
- **An internet connection the first time.** NetBeans then downloads JUnit
  4.13.2 and the Maven plugins from Maven Central. If that is not possible,
  use the scripts in section 4, which need no download.

## 2. Open and run in NetBeans

1. Extract `A2_NetBeans_Project.zip`.
2. In NetBeans choose **File > Open Project**, select the folder
   `LHM-CostEstimation`, and click **Open Project**. NetBeans recognises it as
   a *Java with Maven* project from `pom.xml`. There is nothing to import or
   assemble.
3. Wait for the first build to finish downloading dependencies. The status bar
   shows the progress. If the project shows a warning badge, right-click it and
   choose **Resolve Project Problems** or **Build with Dependencies**.
4. **Run:** press **F6**, or right-click the project and choose **Run**. The
   output window shows the demonstration (section 5). The main class is
   `lhm.app.Main`, and it is already set in `pom.xml` and `nbactions.xml`.
5. **Test:** press **Alt+F6**, or right-click the project and choose **Test**.
   The *Test Results* window should show 77 tests passed.
6. **To print the OCL specification instead of the demo:** right-click
   `Main.java` in `lhm.app`, choose **Run File**, and pass the argument
   `--ocl`. You can also run it from the command line (section 4).

## 3. Run with Maven from the command line

```
mvn test                    # compile and run the 77 JUnit tests
mvn compile exec:java       # run the demonstration
mvn package                 # build target/lhm-cost-estimation-1.0.jar
java -jar target/lhm-cost-estimation-1.0.jar --ocl
```

## 4. Run without Maven or NetBeans

JUnit 4.13.2 and Hamcrest 1.3 are included in `lib/`, so the following work
offline with only a JDK:

| | macOS or Linux | Windows |
|---|---|---|
| Run the demo | `./run-demo.sh` | `run-demo.bat` |
| Print the OCL catalogue | `./run-demo.sh --ocl` | `run-demo.bat --ocl` |
| Run all tests | `./run-tests.sh` | `run-tests.bat` |

The `.sh` scripts were executed when the project was built. The `.bat` scripts
were written for Windows but could not be executed on the build machine.

## 5. What the demonstration shows

`lhm.app.Main` runs the A1 scenario on the seed data and prints each step:

1. **The happy-day scenario.** A self-paying client (course TC-1001) has two
   charges calculated (total GBP 435.00) and accepted.
2. **Rejection and revision.** An insured client (TC-1002, Thames Health
   Insurance) is quoted GBP 4679.50 with surcharges, rejects it, and the
   estimate is revised to revision 2. One charge is replaced, giving GBP
   4219.50, which is accepted.
3. **Each alternate step of the A1 scenario** (1.1, 3.1, 5.1, 1.2 and A6), each
   refused by the OCL constraint named in the output.
4. **The Bridge pattern.** One operation charge is priced by the self-pay
   implementor and by both insurance policies, without changing the charge
   class.
5. **A final OCL invariant check** of every course and estimate.

## 6. Project structure and mapping to the A1 design

Packages follow the components of A1 Figure 7, so each component is a Java
package and each component interface is a Java interface (A1 section 6.4).

```
LHM-CostEstimation/
├── pom.xml, nbactions.xml          NetBeans/Maven project and run configuration
├── run-demo.*, run-tests.*, lib/    offline scripts and JUnit jars
├── docs/                            OCL specification and testing documentation
└── src/
    ├── main/java/lhm/
    │   ├── estimation/   EstimateManagement component (Bridge: Client)
    │   │     CostEstimationInterface   provides interface, 7 system operations (A1 Table 11)
    │   │     CostEstimationSystem      system class; selects the pricing policy
    │   │     CostEstimate, EstimateStatus, TreatmentCourse, Client, Practitioner
    │   ├── charging/     TreatmentCharging component (Bridge: Abstraction, RefinedAbstraction)
    │   │     TreatmentCharge (abstract), ConsultationCharge, OperationCharge, MedicineCharge
    │   ├── pricing/      PricingPolicy (Bridge: Implementor) and ChargeCategory
    │   │     selfpay/    SelfPayPricing component: SelfPayPricingPolicy (ConcreteImplementor A)
    │   │     insurance/  InsurancePricing component: InsurancePricingPolicy (ConcreteImplementor B), InsurancePolicy
    │   ├── ocl/          OCL catalogue (OclConstraint), Contract, violation exceptions
    │   └── app/          Main (demonstration), SeedData, EstimatePrinter
    └── test/java/lhm/    77 JUnit 4 tests: unit, integration and system level
```

The dependencies point one way only. Checked with `jdeps`, there are no
cycles:

- `estimation` depends on `charging`, `pricing`, `selfpay` and `insurance`.
  It is the only package that names the concrete pricing classes, as A1
  section 6.3 requires.
- `charging` depends only on `pricing`.
- `selfpay` and `insurance` depend only on `pricing`.
- Every package depends on `ocl`, and `ocl` depends on nothing.

| A1 element | Java |
|---|---|
| Class diagram classes, attributes and operations (Figures 2 and 4) | One class each, with the same names and types. `double` for money and `LocalDate` for dates, as in A1. |
| Associations with multiplicity 1 | `final` references checked not null (INV1, INV18) |
| Associations with multiplicity 0..1 | Nullable references (INV2, INV3) |
| Associations with multiplicity 0..* | `List` / `Map` |
| Composition "contains" | A private list in `CostEstimate`, exposed read-only. A charge can join one estimate only. |
| Inheritance | `ConsultationCharge`, `OperationCharge`, `MedicineCharge` `extends TreatmentCharge` |
| Interface realisation | `SelfPayPricingPolicy`, `InsurancePricingPolicy` `implements PricingPolicy`; `CostEstimationSystem implements CostEstimationInterface` |
| Sequence diagram (Figure 3) | The method bodies follow the messages: `calculateEstimate` → `calculateTotal` → loop over charges → `calculateAmount` → `calculateBaseAmount` + `applyPricing` |
| Bridge pattern (Figure 4) | `TreatmentCharge` holds a `PricingPolicy`; `calculateAmount()` (Operation) calls `applyPricing()` (OperationImpl) |

Small additions to the A1 design are needed to make it run. Each is
documented in the code:

- **`addTreatmentCourse()` and `findCourse()`.** These set-up methods load the
  seed courses. They are not part of `CostEstimationInterface`, because course
  creation is outside the use case.
- **`checkInvariants()` and `checkAllInvariants()`.** These are the OCL checks.
- **`getBaseAmount()`, `getDetails()` and the getters.** These are for display.
- **`ChargeCategory` is placed in the `pricing` package.** It is part of the
  `PricingPolicy` interface, and placing it there avoids a package cycle.
- **A `Clock` in the system class.** It lets tests fix the decision date.

## 7. How the implementation meets the A2 tasks

**Task 1: Implementation (one use case, OO principles).**
The whole use case is implemented:

- Prepare Cost Estimate
- Calculate Treatment Charges (included)
- Record Client Decision
- Revise Cost Estimate (extending)

Every class carries comments explaining its role and the principles it shows:

- **Encapsulation.** All fields are private, and the estimate's status changes
  only through `calculateTotal`, `accept`, `reject` and `reopen`.
- **Identity, state and behaviour.** `CostEstimate` has a number that never
  changes, a status that does, and operations that change it.
- **Abstraction.** `TreatmentCharge` is an abstract class, and `PricingPolicy`
  and `CostEstimationInterface` are interfaces.
- **Inheritance.** The three charge subclasses inherit from `TreatmentCharge`.
- **Polymorphism.** `calculateAmount()` is sent to every charge, and each
  subclass and pricing policy answers in its own way.
- **Message passing.** The system class calculates nothing itself.
- **The Bridge design pattern.**

**Task 2: OCL.** There are 56 OCL statements:

- 19 invariants
- 17 pre-conditions
- 19 post-conditions
- 1 definition

They use `@pre`, `result`, `iterate`, `collect`/`sum`, `forAll`, `exists`,
`select`, `reject`, `oclIsTypeOf` and navigation across associations, and they
state every multiplicity (`->size() = 1`, `->size() <= 1`, `->notEmpty()`).
They are listed with 14 business rules in `docs/OCL_Specification.md`. The
"software to implement the OCL statements" is the `lhm.ocl` package.
`Contract.require`/`ensure`/`invariant` turn each statement into a run-time
check that names the rule when it fails, and `checkAllInvariants()` checks the
whole system.

**Task 3: Unit tests.** 77 JUnit tests at unit, integration and system level.
They are made up of 36 positive, 32 negative and 9 boundary tests. Every
negative test checks that the expected OCL constraint refused the call. The
suite also includes:

- seed data (`SeedData`) and a fixed test clock;
- hand-calculated expected values;
- a traceability test from the OCL catalogue to the code;
- a fault-injection check.

`docs/Testing.md` gives the genuine results and the instructions to launch the
system and its tests.

**Task 4: Maintenance and sustainable software engineering** is a written
discussion for the report. The code gives it concrete material:

- The Bridge lets new payers and new charge types be added without editing
  existing classes.
- The packages are separate components.
- The contracts and tests act as living documentation.

The known weaknesses to discuss are listed at the end of `docs/Testing.md`.

## 8. Verification performed

- The code compiles with `javac --release 11 -Xlint:all` with no warnings.
- The demonstration ran with the results shown above.
- All 77 tests passed on 19 December 2026 (OpenJDK 21, JUnit 4.13.2, run
  through `run-tests.sh`).
- `pom.xml` and `nbactions.xml` were checked to be well-formed XML.

**Not done on the build machine:** opening the project in NetBeans, and running
`mvn test`. Maven could not download its plugins without an internet
connection. Do these once on your own computer (section 2) and keep a
screenshot of the Test Results window for the report.
