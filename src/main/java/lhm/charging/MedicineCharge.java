package lhm.charging;

import lhm.ocl.Contract;
import lhm.ocl.OclConstraint;
import lhm.pricing.ChargeCategory;

/**
 * A <b>RefinedAbstraction</b>: a charge for medicines and tablets, including
 * vaccines (A1 assumption A4). Base amount = unit price x quantity.
 */
public class MedicineCharge extends TreatmentCharge {

    private final double unitPrice;
    private final int quantity;

    /**
     * @throws lhm.ocl.InvariantViolationException if the price is negative or the
     *         quantity is below one (INV16), or the description is blank (INV13)
     */
    public MedicineCharge(String description, double unitPrice, int quantity) {
        super(description);
        Contract.invariant(unitPrice >= 0 && quantity >= 1, OclConstraint.INV_MEDICINE_VALUES);
        this.unitPrice = unitPrice;
        this.quantity = quantity;
    }

    /** OCL POST19: {@code result = self.unitPrice * self.quantity}. */
    @Override
    protected double calculateBaseAmount() {
        return unitPrice * quantity;
    }

    @Override
    public ChargeCategory getCategory() {
        return ChargeCategory.MEDICINE;
    }

    @Override
    public String getDetails() {
        return String.format("%d unit(s) x %.2f", quantity, unitPrice);
    }

    public double getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }
}
