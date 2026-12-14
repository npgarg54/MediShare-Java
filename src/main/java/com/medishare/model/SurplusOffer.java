package com.medishare.model;

import java.time.LocalDate;

/** A transferable batch offered by another facility. */
public class SurplusOffer {
    private final int sourceFacilityId;
    private final String sourceFacilityName;
    private final int medicineId;
    private final String medicineCode;
    private final String medicineName;
    private final String strength;
    private final String dosageForm;
    private final int reorderLevel;
    private final int usableQuantity;
    private final int surplusQuantity;
    private final int batchId;
    private final String batchNumber;
    private final int batchQuantity;
    private final int requestableQuantity;
    private final LocalDate expiryDate;

    public SurplusOffer(int sourceFacilityId, String sourceFacilityName, int medicineId,
                        String medicineCode, String medicineName, String strength, String dosageForm,
                        int reorderLevel, int usableQuantity, int surplusQuantity, int batchId,
                        String batchNumber, int batchQuantity, int requestableQuantity, LocalDate expiryDate) {
        this.sourceFacilityId = sourceFacilityId;
        this.sourceFacilityName = sourceFacilityName;
        this.medicineId = medicineId;
        this.medicineCode = medicineCode;
        this.medicineName = medicineName;
        this.strength = strength;
        this.dosageForm = dosageForm;
        this.reorderLevel = reorderLevel;
        this.usableQuantity = usableQuantity;
        this.surplusQuantity = surplusQuantity;
        this.batchId = batchId;
        this.batchNumber = batchNumber;
        this.batchQuantity = batchQuantity;
        this.requestableQuantity = requestableQuantity;
        this.expiryDate = expiryDate;
    }

    public int getSourceFacilityId() { return sourceFacilityId; }
    public String getSourceFacilityName() { return sourceFacilityName; }
    public int getMedicineId() { return medicineId; }
    public String getMedicineCode() { return medicineCode; }
    public String getMedicineName() { return medicineName; }
    public String getStrength() { return strength; }
    public String getDosageForm() { return dosageForm; }
    public int getReorderLevel() { return reorderLevel; }
    public int getUsableQuantity() { return usableQuantity; }
    public int getSurplusQuantity() { return surplusQuantity; }
    public int getBatchId() { return batchId; }
    public String getBatchNumber() { return batchNumber; }
    public int getBatchQuantity() { return batchQuantity; }
    public int getRequestableQuantity() { return requestableQuantity; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public String getMedicineDisplayName() { return medicineName + " " + strength + " (" + dosageForm + ")"; }
}
