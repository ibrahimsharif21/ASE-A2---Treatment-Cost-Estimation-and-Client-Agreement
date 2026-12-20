package lhm.ocl;

/**
 * The catalogue of every OCL statement in the specification of the
 * Estimate Treatment Cost use case.
 *
 * <p>Each constant holds the OCL text exactly as it appears in the
 * specification (docs/OCL_Specification.md), so the specification and the code
 * cannot drift apart. The Java code that implements a constraint refers to its
 * constant, for example {@code Contract.require(..., OclConstraint.PRE_ESTIMATE_IS_DRAFT)},
 * which makes every rule traceable from the OCL to the code and to its unit test.</p>
 *
 * <p>Role names follow the A1 class diagram: a TreatmentCourse has a
 * {@code client}, a {@code contactPractitioner}, an optional
 * {@code insurancePolicy} and an optional {@code costEstimate}; a CostEstimate
 * has a {@code course} and {@code charges}; a TreatmentCharge has a
 * {@code pricingPolicy}; the system class {@code manages} its {@code courses}.</p>
 *
 * <p>Where one constraint applies to several operations (for example PRE3,
 * which six system operations share), its context line lists those operations.
 * This is a shorthand to avoid repetition: in strict OCL the constraint would
 * be written once under the context of each operation.</p>
 *
 * <p>Run {@code lhm.app.Main --ocl} to print the whole catalogue.</p>
 */
public enum OclConstraint {

    // ------------------------------------------------------------------
    // Helper definition used by the operation contracts
    // ------------------------------------------------------------------

    DEF_ESTIMATE("DEF1", "estimate", ConstraintKind.DEFINITION,
            "CostEstimationSystem",
            "def: estimate(n : String) : CostEstimate =\n"
            + "    self.courses.costEstimate->any(e | e.estimateNumber = n)",
            "Finds the estimate with a given number among the estimates of all managed courses."),

    // ------------------------------------------------------------------
    // Invariants: multiplicities and navigation
    // ------------------------------------------------------------------

    INV_COURSE_PARTICIPANTS("INV1", "mandatoryParticipants", ConstraintKind.INVARIANT,
            "TreatmentCourse",
            "inv mandatoryParticipants:\n"
            + "    self.courseNumber.size() > 0 and\n"
            + "    self.client->size() = 1 and self.contactPractitioner->size() = 1",
            "A treatment course has a number, exactly one client and exactly one contact practitioner "
            + "(multiplicity 1 on 'undergoes' and 'allocated to')."),

    INV_COURSE_ONE_PAYER("INV2", "onePayer", ConstraintKind.INVARIANT,
            "TreatmentCourse",
            "inv onePayer:\n"
            + "    self.insurancePolicy->size() <= 1",
            "A course is paid by the client or by at most one insurance policy (multiplicity 0..1, assumption A1)."),

    INV_COURSE_ESTIMATE_LINK("INV3", "oneEstimateAtMost", ConstraintKind.INVARIANT,
            "TreatmentCourse",
            "inv oneEstimateAtMost:\n"
            + "    self.costEstimate->size() <= 1 and\n"
            + "    self.costEstimate->forAll(e | e.course = self)",
            "A course has no estimate or exactly one (multiplicity 0..1), and that estimate points back to the course."),

    INV_UNIQUE_COURSE_NUMBERS("INV4", "uniqueCourseNumbers", ConstraintKind.INVARIANT,
            "CostEstimationSystem",
            "inv uniqueCourseNumbers:\n"
            + "    self.courses->forAll(c1, c2 | c1 <> c2 implies c1.courseNumber <> c2.courseNumber)",
            "No two managed treatment courses share a course number."),

    INV_UNIQUE_ESTIMATE_NUMBERS("INV5", "uniqueEstimateNumbers", ConstraintKind.INVARIANT,
            "CostEstimationSystem",
            "inv uniqueEstimateNumbers:\n"
            + "    self.courses.costEstimate->forAll(e1, e2 |\n"
            + "        e1 <> e2 implies e1.estimateNumber <> e2.estimateNumber)",
            "Every estimate has its own estimate number, so it can be identified (identity)."),

    INV_UNIQUE_CHARGE_NUMBERS("INV6", "uniqueChargeNumbers", ConstraintKind.INVARIANT,
            "CostEstimate",
            "inv uniqueChargeNumbers:\n"
            + "    self.charges->forAll(c | c.chargeNumber >= 1) and\n"
            + "    self.charges->forAll(c1, c2 | c1 <> c2 implies c1.chargeNumber <> c2.chargeNumber)",
            "Within an estimate every charge has its own positive charge number."),

    INV_CHARGES_ONCE_CALCULATED("INV7", "chargesOnceCalculated", ConstraintKind.INVARIANT,
            "CostEstimate",
            "inv chargesOnceCalculated:\n"
            + "    self.status <> EstimateStatus::DRAFT implies self.charges->size() >= 1",
            "A draft may be empty, but a calculated, accepted or rejected estimate has at least one charge "
            + "(the constraint note in the A1 class diagram: multiplicity 1..* once calculated)."),

    INV_TOTAL_MATCHES_CHARGES("INV8", "totalMatchesCharges", ConstraintKind.INVARIANT,
            "CostEstimate",
            "inv totalMatchesCharges:\n"
            + "    self.status <> EstimateStatus::DRAFT implies\n"
            + "        self.totalCost = self.charges->collect(c | c.calculateAmount())->sum()",
            "Once calculated, the total cost is the sum of the amounts of the charges, including any surcharge."),

    INV_DRAFT_TOTAL_ZERO("INV9", "draftTotalIsZero", ConstraintKind.INVARIANT,
            "CostEstimate",
            "inv draftTotalIsZero:\n"
            + "    self.status = EstimateStatus::DRAFT implies self.totalCost = 0",
            "A draft has not been calculated, so it shows no total."),

    INV_DECISION_DATE("INV10", "decisionDateOnlyWhenDecided", ConstraintKind.INVARIANT,
            "CostEstimate",
            "inv decisionDateOnlyWhenDecided:\n"
            + "    (self.status = EstimateStatus::ACCEPTED or self.status = EstimateStatus::REJECTED)\n"
            + "        = self.decisionDate->notEmpty()",
            "The decision date is recorded exactly when the client has accepted or rejected the estimate."),

    INV_REVISION_NUMBER("INV11", "revisionNumberPositive", ConstraintKind.INVARIANT,
            "CostEstimate",
            "inv revisionNumberPositive:\n"
            + "    self.estimateNumber.size() > 0 and self.revisionNumber >= 1",
            "Every estimate has a number and starts at revision 1; each revision adds one."),

    INV_PRICING_MATCHES_PAYER("INV12", "pricingMatchesPayer", ConstraintKind.INVARIANT,
            "CostEstimate",
            "inv pricingMatchesPayer:\n"
            + "    self.charges->forAll(c |\n"
            + "        if self.course.insurancePolicy->notEmpty()\n"
            + "        then c.pricingPolicy.oclIsTypeOf(InsurancePricingPolicy) and\n"
            + "             c.pricingPolicy.oclAsType(InsurancePricingPolicy).insurancePolicy\n"
            + "                 = self.course.insurancePolicy\n"
            + "        else c.pricingPolicy.oclIsTypeOf(SelfPayPricingPolicy)\n"
            + "        endif)",
            "Every charge is priced for whoever pays: the course's insurance policy if it has one, "
            + "otherwise self-pay (one payer per estimate, assumption A1; the Bridge implementor)."),

    INV_CHARGE_DESCRIPTION("INV13", "hasDescription", ConstraintKind.INVARIANT,
            "TreatmentCharge",
            "inv hasDescription:\n"
            + "    self.description.size() > 0",
            "Every charge says what it is for."),

    INV_CONSULTATION_VALUES("INV14", "validConsultation", ConstraintKind.INVARIANT,
            "ConsultationCharge",
            "inv validConsultation:\n"
            + "    self.sessionFee >= 0 and self.numberOfSessions >= 1",
            "Fees are not negative and at least one session is charged (scenario alternate step 3.1)."),

    INV_OPERATION_VALUES("INV15", "validOperation", ConstraintKind.INVARIANT,
            "OperationCharge",
            "inv validOperation:\n"
            + "    self.procedureFee >= 0 and self.practitionerFee >= 0 and\n"
            + "    self.numberOfPractitioners >= 1",
            "Fees are not negative and at least one practitioner performs the operation."),

    INV_MEDICINE_VALUES("INV16", "validMedicine", ConstraintKind.INVARIANT,
            "MedicineCharge",
            "inv validMedicine:\n"
            + "    self.unitPrice >= 0 and self.quantity >= 1",
            "The unit price is not negative and the quantity is above zero (scenario alternate step 3.1)."),

    INV_INSURANCE_POLICY_VALUES("INV17", "validPolicy", ConstraintKind.INVARIANT,
            "InsurancePolicy",
            "inv validPolicy:\n"
            + "    self.policyNumber.size() > 0 and self.insurerName.size() > 0 and\n"
            + "    self.consultationSurcharge >= 0 and self.operationSurcharge >= 0 and\n"
            + "    self.medicineSurcharge >= 0",
            "A policy is identified and its surcharge rates are not negative (a rate of 0.10 means 10%)."),

    INV_INSURANCE_PRICING_HAS_POLICY("INV18", "pricedFromPolicy", ConstraintKind.INVARIANT,
            "InsurancePricingPolicy",
            "inv pricedFromPolicy:\n"
            + "    self.insurancePolicy->size() = 1",
            "Insurance pricing always reads its rates from exactly one insurance policy ('uses rates of', multiplicity 1)."),

    INV_PERSON_IDENTITY("INV19", "hasIdentity", ConstraintKind.INVARIANT,
            "Client, Practitioner",
            "context Client inv hasIdentity:\n"
            + "    self.clientNumber.size() > 0 and self.name.size() > 0\n"
            + "context Practitioner inv hasIdentity:\n"
            + "    self.staffNumber.size() > 0 and self.name.size() > 0",
            "Clients and practitioners are identified by a number and have a name."),

    // ------------------------------------------------------------------
    // System operations (CostEstimationInterface, A1 Table 11)
    // ------------------------------------------------------------------

    PRE_COURSE_EXISTS("PRE1", "courseExists", ConstraintKind.PRECONDITION,
            "CostEstimationSystem::createEstimate(courseNumber : String) : String",
            "pre courseExists:\n"
            + "    self.courses->exists(c | c.courseNumber = courseNumber)",
            "An estimate can only be created for a known treatment course (alternate step 1.1)."),

    PRE_NO_ESTIMATE_YET("PRE2", "noEstimateYet", ConstraintKind.PRECONDITION,
            "CostEstimationSystem::createEstimate(courseNumber : String) : String",
            "pre noEstimateYet:\n"
            + "    self.courses->select(c | c.courseNumber = courseNumber)\n"
            + "        ->forAll(c | c.costEstimate->isEmpty())",
            "A course is costed once; a rejected estimate is revised, not replaced (alternate step 1.1)."),

    POST_NEW_DRAFT_ESTIMATE("POST1", "newDraftEstimate", ConstraintKind.POSTCONDITION,
            "CostEstimationSystem::createEstimate(courseNumber : String) : String",
            "post newDraftEstimate:\n"
            + "    let e : CostEstimate = self.estimate(result) in\n"
            + "    e.course.courseNumber = courseNumber and e.status = EstimateStatus::DRAFT and\n"
            + "    e.revisionNumber = 1 and e.totalCost = 0 and e.charges->isEmpty()",
            "A new, empty draft estimate at revision 1 is linked to the course and its number is returned."),

    PRE_ESTIMATE_EXISTS("PRE3", "estimateExists", ConstraintKind.PRECONDITION,
            "CostEstimationSystem::addCharge, removeCharge, calculateEstimate, recordClientDecision, "
            + "reviseEstimate, getEstimate (estimateNumber : String, ...)",
            "pre estimateExists:\n"
            + "    self.courses.costEstimate->exists(e | e.estimateNumber = estimateNumber)",
            "Every operation on an estimate needs an estimate with that number."),

    PRE_ESTIMATE_IS_DRAFT("PRE4", "estimateIsDraft", ConstraintKind.PRECONDITION,
            "CostEstimationSystem::addCharge, removeCharge, calculateEstimate (estimateNumber : String, ...)",
            "pre estimateIsDraft:\n"
            + "    self.estimate(estimateNumber).status = EstimateStatus::DRAFT",
            "Charges can only be changed, and the total only calculated, while the estimate is a draft; "
            + "an accepted estimate cannot be changed (assumption A6)."),

    PRE_NEW_CHARGE("PRE5", "newCharge", ConstraintKind.PRECONDITION,
            "CostEstimationSystem::addCharge(estimateNumber : String, charge : TreatmentCharge)",
            "pre newCharge:\n"
            + "    charge->notEmpty() and charge.chargeNumber = 0",
            "A charge is given, and it does not already belong to an estimate (composition: one owner)."),

    POST_CHARGE_ADDED("POST2", "chargeAdded", ConstraintKind.POSTCONDITION,
            "CostEstimationSystem::addCharge(estimateNumber : String, charge : TreatmentCharge)",
            "post chargeAdded:\n"
            + "    let e : CostEstimate = self.estimate(estimateNumber) in\n"
            + "    e.charges = e.charges@pre->including(charge) and\n"
            + "    e.charges@pre->forAll(c | c.chargeNumber < charge.chargeNumber)",
            "The charge is now part of the estimate and has the next charge number (A1 Table 11)."),

    POST_PRICING_FOR_PAYER("POST3", "pricingForPayer", ConstraintKind.POSTCONDITION,
            "CostEstimationSystem::addCharge(estimateNumber : String, charge : TreatmentCharge)",
            "post pricingForPayer:\n"
            + "    if self.estimate(estimateNumber).course.insurancePolicy->notEmpty()\n"
            + "    then charge.pricingPolicy.oclIsTypeOf(InsurancePricingPolicy)\n"
            + "    else charge.pricingPolicy.oclIsTypeOf(SelfPayPricingPolicy)\n"
            + "    endif",
            "The system selects the pricing policy for the payer of the course (A1 section 5.2, change 4)."),

    PRE_CHARGE_EXISTS("PRE6", "chargeExists", ConstraintKind.PRECONDITION,
            "CostEstimationSystem::removeCharge(estimateNumber : String, chargeNumber : Integer)",
            "pre chargeExists:\n"
            + "    self.estimate(estimateNumber).charges->exists(c | c.chargeNumber = chargeNumber)",
            "Only a charge that is in the estimate can be removed."),

    POST_CHARGE_REMOVED("POST4", "chargeRemoved", ConstraintKind.POSTCONDITION,
            "CostEstimationSystem::removeCharge(estimateNumber : String, chargeNumber : Integer)",
            "post chargeRemoved:\n"
            + "    let e : CostEstimate = self.estimate(estimateNumber) in\n"
            + "    e.charges = e.charges@pre->reject(c | c.chargeNumber = chargeNumber)",
            "Exactly that charge is removed and the others are kept."),

    PRE_HAS_CHARGES("PRE7", "hasCharges", ConstraintKind.PRECONDITION,
            "CostEstimationSystem::calculateEstimate(estimateNumber : String) : Real",
            "pre hasCharges:\n"
            + "    self.estimate(estimateNumber).charges->notEmpty()",
            "An estimate needs at least one charge before it can be calculated (alternate step 5.1)."),

    POST_TOTAL_CALCULATED("POST5", "totalCalculated", ConstraintKind.POSTCONDITION,
            "CostEstimationSystem::calculateEstimate(estimateNumber : String) : Real",
            "post totalCalculated:\n"
            + "    let e : CostEstimate = self.estimate(estimateNumber) in\n"
            + "    result = e.charges->iterate(c : TreatmentCharge; total : Real = 0 |\n"
            + "                 total + c.calculateAmount()) and\n"
            + "    e.totalCost = result and e.status = EstimateStatus::CALCULATED",
            "The total is the sum of the charge amounts, it is stored, and the estimate is calculated."),

    PRE_ESTIMATE_IS_CALCULATED("PRE8", "estimateIsCalculated", ConstraintKind.PRECONDITION,
            "CostEstimationSystem::recordClientDecision(estimateNumber : String, agreed : Boolean)",
            "pre estimateIsCalculated:\n"
            + "    self.estimate(estimateNumber).status = EstimateStatus::CALCULATED",
            "The client can only decide on a calculated estimate (inferred rule I3, alternate step 1.2)."),

    POST_DECISION_RECORDED("POST6", "decisionRecorded", ConstraintKind.POSTCONDITION,
            "CostEstimationSystem::recordClientDecision(estimateNumber : String, agreed : Boolean)",
            "post decisionRecorded:\n"
            + "    let e : CostEstimate = self.estimate(estimateNumber) in\n"
            + "    (if agreed then e.status = EstimateStatus::ACCEPTED\n"
            + "     else e.status = EstimateStatus::REJECTED endif) and\n"
            + "    e.decisionDate->notEmpty() and e.totalCost = e.totalCost@pre",
            "The estimate is accepted or rejected, the decision date is recorded and the agreed cost is unchanged."),

    PRE_ESTIMATE_IS_REJECTED("PRE9", "estimateIsRejected", ConstraintKind.PRECONDITION,
            "CostEstimationSystem::reviseEstimate(estimateNumber : String)",
            "pre estimateIsRejected:\n"
            + "    self.estimate(estimateNumber).status = EstimateStatus::REJECTED",
            "Only a rejected estimate is revised (extend condition {client rejects the estimate})."),

    POST_ESTIMATE_REOPENED("POST7", "estimateReopened", ConstraintKind.POSTCONDITION,
            "CostEstimationSystem::reviseEstimate(estimateNumber : String)",
            "post estimateReopened:\n"
            + "    let e : CostEstimate = self.estimate(estimateNumber) in\n"
            + "    e.status = EstimateStatus::DRAFT and\n"
            + "    e.revisionNumber = e.revisionNumber@pre + 1 and\n"
            + "    e.totalCost = 0 and e.decisionDate->isEmpty() and e.charges = e.charges@pre",
            "The estimate becomes a draft again with the next revision number; its charges are kept (A1 Table 11)."),

    POST_ESTIMATE_RETURNED("POST8", "estimateReturned", ConstraintKind.POSTCONDITION,
            "CostEstimationSystem::getEstimate(estimateNumber : String) : CostEstimate",
            "post estimateReturned:\n"
            + "    result = self.estimate(estimateNumber)",
            "A query: the estimate is returned and nothing is changed."),

    // ------------------------------------------------------------------
    // Operations of the domain classes
    // ------------------------------------------------------------------

    PRE_ADD_TO_DRAFT("PRE10", "addToDraft", ConstraintKind.PRECONDITION,
            "CostEstimate::addCharge(charge : TreatmentCharge)",
            "pre addToDraft:\n"
            + "    self.status = EstimateStatus::DRAFT and charge->notEmpty() and\n"
            + "    charge.chargeNumber = 0 and charge.pricingPolicy->notEmpty()",
            "Only a draft accepts charges, and each new charge must already know how it is priced."),

    POST_ADDED_TO_ESTIMATE("POST9", "addedToEstimate", ConstraintKind.POSTCONDITION,
            "CostEstimate::addCharge(charge : TreatmentCharge)",
            "post addedToEstimate:\n"
            + "    self.charges->size() = self.charges@pre->size() + 1 and\n"
            + "    self.charges->includes(charge)",
            "The estimate holds one more charge, the one that was added."),

    PRE_REMOVE_FROM_DRAFT("PRE11", "removeFromDraft", ConstraintKind.PRECONDITION,
            "CostEstimate::removeCharge(chargeNumber : Integer)",
            "pre removeFromDraft:\n"
            + "    self.status = EstimateStatus::DRAFT and\n"
            + "    self.charges->exists(c | c.chargeNumber = chargeNumber)",
            "Only an existing charge of a draft can be removed."),

    POST_REMOVED_FROM_ESTIMATE("POST10", "removedFromEstimate", ConstraintKind.POSTCONDITION,
            "CostEstimate::removeCharge(chargeNumber : Integer)",
            "post removedFromEstimate:\n"
            + "    self.charges->size() = self.charges@pre->size() - 1 and\n"
            + "    not self.charges->exists(c | c.chargeNumber = chargeNumber)",
            "The estimate holds one charge fewer, and the removed charge is gone (composition: it is deleted)."),

    PRE_CALCULATE_TOTAL("PRE12", "calculableDraft", ConstraintKind.PRECONDITION,
            "CostEstimate::calculateTotal() : Real",
            "pre calculableDraft:\n"
            + "    self.status = EstimateStatus::DRAFT and self.charges->notEmpty()",
            "Only a draft with at least one charge can be calculated."),

    POST_CALCULATE_TOTAL("POST11", "totalOfCharges", ConstraintKind.POSTCONDITION,
            "CostEstimate::calculateTotal() : Real",
            "post totalOfCharges:\n"
            + "    result = self.charges->collect(c | c.calculateAmount())->sum() and\n"
            + "    self.totalCost = result and self.status = EstimateStatus::CALCULATED",
            "The total is the sum of the amounts of the charges (polymorphic message calculateAmount())."),

    PRE_DECIDE("PRE13", "decideOnCalculated", ConstraintKind.PRECONDITION,
            "CostEstimate::accept(decisionDate : Date), CostEstimate::reject(decisionDate : Date)",
            "pre decideOnCalculated:\n"
            + "    self.status = EstimateStatus::CALCULATED and decisionDate->notEmpty()",
            "A decision is made on a calculated estimate, on a known date."),

    POST_ACCEPTED("POST12", "accepted", ConstraintKind.POSTCONDITION,
            "CostEstimate::accept(decisionDate : Date)",
            "post accepted:\n"
            + "    self.status = EstimateStatus::ACCEPTED and self.decisionDate = decisionDate",
            "The client's agreement and its date are recorded."),

    POST_REJECTED("POST13", "rejected", ConstraintKind.POSTCONDITION,
            "CostEstimate::reject(decisionDate : Date)",
            "post rejected:\n"
            + "    self.status = EstimateStatus::REJECTED and self.decisionDate = decisionDate",
            "The client's rejection and its date are recorded."),

    PRE_REOPEN("PRE14", "reopenRejected", ConstraintKind.PRECONDITION,
            "CostEstimate::reopen()",
            "pre reopenRejected:\n"
            + "    self.status = EstimateStatus::REJECTED",
            "Only a rejected estimate can be reopened for revision."),

    POST_REOPENED("POST14", "reopened", ConstraintKind.POSTCONDITION,
            "CostEstimate::reopen()",
            "post reopened:\n"
            + "    self.status = EstimateStatus::DRAFT and\n"
            + "    self.revisionNumber = self.revisionNumber@pre + 1 and\n"
            + "    self.totalCost = 0 and self.decisionDate->isEmpty()",
            "The estimate is a draft again with the next revision number."),

    PRE_PRICING_POLICY_SET("PRE15", "hasPricingPolicy", ConstraintKind.PRECONDITION,
            "TreatmentCharge::calculateAmount() : Real",
            "pre hasPricingPolicy:\n"
            + "    self.pricingPolicy->notEmpty()",
            "A charge can only be priced once it is linked to a pricing policy (Bridge: abstraction to implementor)."),

    POST_AMOUNT_PRICED("POST15", "amountPriced", ConstraintKind.POSTCONDITION,
            "TreatmentCharge::calculateAmount() : Real",
            "post amountPriced:\n"
            + "    result = self.pricingPolicy.applyPricing(self.calculateBaseAmount(), self.getCategory())\n"
            + "    and result >= self.calculateBaseAmount()",
            "The amount is the base amount priced by the implementor; pricing never reduces the base amount."),

    PRE_SET_PRICING_POLICY("PRE16", "policyFixedOnceAdded", ConstraintKind.PRECONDITION,
            "TreatmentCharge::setPricingPolicy(policy : PricingPolicy)",
            "pre policyFixedOnceAdded:\n"
            + "    policy->notEmpty() and self.chargeNumber = 0",
            "A charge is linked to a real pricing policy ('is priced by', multiplicity 1), and the link is "
            + "fixed once the charge belongs to an estimate, so a priced amount cannot change behind the "
            + "estimate's back (protects INV8 and INV12)."),

    PRE_APPLY_PRICING("PRE17", "validBaseAmount", ConstraintKind.PRECONDITION,
            "PricingPolicy::applyPricing(baseAmount : Real, category : ChargeCategory) : Real",
            "pre validBaseAmount:\n"
            + "    baseAmount >= 0 and category->notEmpty()",
            "Pricing is applied to a non-negative base amount of a known category."),

    POST_SELF_PAY_PRICING("POST16", "selfPayPrice", ConstraintKind.POSTCONDITION,
            "SelfPayPricingPolicy::applyPricing(baseAmount : Real, category : ChargeCategory) : Real",
            "post selfPayPrice:\n"
            + "    result = baseAmount",
            "When the client pays, the base amount stands (A1 Table 8, step 3)."),

    POST_INSURANCE_PRICING("POST17", "insurancePrice", ConstraintKind.POSTCONDITION,
            "InsurancePricingPolicy::applyPricing(baseAmount : Real, category : ChargeCategory) : Real",
            "post insurancePrice:\n"
            + "    result = baseAmount * (1 + self.insurancePolicy.getSurchargeRate(category))",
            "An insurance policy adds the surcharge it sets for that type of treatment (case study; A1 Table 8, 3.1)."),

    POST_SURCHARGE_RATE("POST18", "rateForCategory", ConstraintKind.POSTCONDITION,
            "InsurancePolicy::getSurchargeRate(category : ChargeCategory) : Real",
            "post rateForCategory:\n"
            + "    result = if category = ChargeCategory::CONSULTATION then self.consultationSurcharge\n"
            + "             else if category = ChargeCategory::OPERATION then self.operationSurcharge\n"
            + "             else self.medicineSurcharge endif endif",
            "Surcharges depend on the treatment type (case study: surcharges depend on treatment types and medicines)."),

    POST_BASE_AMOUNT("POST19", "baseAmount", ConstraintKind.POSTCONDITION,
            "ConsultationCharge / OperationCharge / MedicineCharge::calculateBaseAmount() : Real",
            "context ConsultationCharge::calculateBaseAmount() : Real\n"
            + "post: result = self.sessionFee * self.numberOfSessions\n"
            + "context OperationCharge::calculateBaseAmount() : Real\n"
            + "post: result = self.procedureFee + self.practitionerFee * self.numberOfPractitioners\n"
            + "context MedicineCharge::calculateBaseAmount() : Real\n"
            + "post: result = self.unitPrice * self.quantity",
            "Each kind of charge works out its base amount in its own way (polymorphism, A1 section 3.5).");

    private final String id;
    private final String name;
    private final ConstraintKind kind;
    private final String context;
    private final String expression;
    private final String description;

    OclConstraint(String id, String name, ConstraintKind kind, String context, String expression,
                  String description) {
        this.id = id;
        this.name = name;
        this.kind = kind;
        this.context = context;
        this.expression = expression;
        this.description = description;
    }

    /** @return the identifier used in the specification, for example {@code PRE4}. */
    public String getId() {
        return id;
    }

    /** @return the name of the constraint as written after {@code inv}, {@code pre} or {@code post}. */
    public String getName() {
        return name;
    }

    public ConstraintKind getKind() {
        return kind;
    }

    /** @return the OCL context: a class, or a class and an operation. */
    public String getContext() {
        return context;
    }

    /** @return the OCL expression. */
    public String getExpression() {
        return expression;
    }

    /** @return the business rule in plain English. */
    public String getDescription() {
        return description;
    }

    /** @return the full OCL statement, starting with its context. */
    public String toOcl() {
        if (expression.startsWith("context ")) {
            return expression;
        }
        return "context " + context + "\n" + expression;
    }
}
