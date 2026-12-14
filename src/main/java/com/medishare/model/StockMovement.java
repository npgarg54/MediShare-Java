package com.medishare.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class StockMovement {
    private final int movementId;
    private final int requestId;
    private final String medicineName;
    private final String batchNumber;
    private final LocalDate expiryDate;
    private final String movementType;
    private final int quantity;
    private final String sourceFacilityName;
    private final String destinationFacilityName;
    private final LocalDateTime createdAt;

    public StockMovement(int movementId, int requestId, String medicineName, String batchNumber,
                         LocalDate expiryDate, String movementType, int quantity,
                         String sourceFacilityName, String destinationFacilityName, LocalDateTime createdAt) {
        this.movementId = movementId;
        this.requestId = requestId;
        this.medicineName = medicineName;
        this.batchNumber = batchNumber;
        this.expiryDate = expiryDate;
        this.movementType = movementType;
        this.quantity = quantity;
        this.sourceFacilityName = sourceFacilityName;
        this.destinationFacilityName = destinationFacilityName;
        this.createdAt = createdAt;
    }

    public int getMovementId() { return movementId; }
    public int getRequestId() { return requestId; }
    public String getMedicineName() { return medicineName; }
    public String getBatchNumber() { return batchNumber; }
    public LocalDate getExpiryDate() { return expiryDate; }
    public String getMovementType() { return movementType; }
    public int getQuantity() { return quantity; }
    public String getSourceFacilityName() { return sourceFacilityName; }
    public String getDestinationFacilityName() { return destinationFacilityName; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
