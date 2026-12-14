package com.medishare.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** One transfer request covers one medicine from one source batch. */
public class TransferRequest {
    private final int requestId;
    private final int sourceFacilityId;
    private final String sourceFacilityName;
    private final int destinationFacilityId;
    private final String destinationFacilityName;
    private final int medicineId;
    private final String medicineCode;
    private final String medicineName;
    private final String strength;
    private final int batchId;
    private final String batchNumber;
    private final LocalDate expiryDate;
    private final int requestedQuantity;
    private final String status;
    private final String requesterName;
    private final String reviewerName;
    private final LocalDateTime requestedAt;
    private final LocalDateTime reviewedAt;
    private final LocalDateTime completedAt;

    public TransferRequest(int requestId, int sourceFacilityId, String sourceFacilityName,
                           int destinationFacilityId, String destinationFacilityName, int medicineId,
                           String medicineCode, String medicineName, String strength, int batchId,
                           String batchNumber, LocalDate expiryDate, int requestedQuantity, String status,
                           String requesterName, String reviewerName, LocalDateTime requestedAt,
                           LocalDateTime reviewedAt, LocalDateTime completedAt) {
        this.requestId = requestId;
        this.sourceFacilityId = sourceFacilityId;
        this.sourceFacilityName = sourceFacilityName;
        this.destinationFacilityId = destinationFacilityId;
        this.destinationFacilityName = destinationFacilityName;
        this.medicineId = medicineId;
        this.medicineCode = medicineCode;
        this.medicineName = medicineName;
        this.strength = strength;
        this.batchId = batchId;
        this.batchNumber = batchNumber;
        this.expiryDate = expiryDate;
        this.requestedQuantity = requestedQuantity;
        this.status = status;
        this.requesterName = requesterName;
        this.reviewerName = reviewerName;
        this.requestedAt = requestedAt;
        this.reviewedAt = reviewedAt;
        this.completedAt = completedAt;
    }

    public int getRequestId() { return requestId; }
    public int getSourceFacilityId() { return sourceFacilityId; }
    public String getSourceFacilityName() { return sourceFacilityName; }
    public int getDestinationFacilityId() { return destinationFacilityId; }
    public String getDestinationFacilityName() { return destinationFacilityName; }
    public int getMedicineId() { return medicineId; }
    public String getMedicineCode() { return medicineCode; }
    public String getMedicineName() { return medicineName; }
    public String getStrength() { return strength; }
    public int getBatchId() { return batchId; }
    public String getBatchNumber() { return batchNumber; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public int getRequestedQuantity() { return requestedQuantity; }
    public String getStatus() { return status; }
    public String getRequesterName() { return requesterName; }
    public String getReviewerName() { return reviewerName; }
    public LocalDateTime getRequestedAt() { return requestedAt; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
    public LocalDateTime getCompletedAt() { return completedAt; }
}
