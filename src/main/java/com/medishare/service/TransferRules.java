package com.medishare.service;

import java.time.LocalDate;

/** Small, independently testable rules for medicine redistribution. */
public final class TransferRules {
    public static final int MINIMUM_EXPIRY_DAYS = 60;

    private TransferRules() {
    }

    public static int calculateSurplus(int usableQuantity, int reorderLevel) {
        if (usableQuantity < 0 || reorderLevel < 0)
            throw new IllegalArgumentException("Stock and reorder level cannot be negative.");
        return Math.max(0, usableQuantity - reorderLevel);
    }

    public static int calculateRequestableQuantity(int batchQuantity, int surplusQuantity) {
        if (batchQuantity < 0 || surplusQuantity < 0)
            throw new IllegalArgumentException("Quantities cannot be negative.");
        return Math.min(batchQuantity, surplusQuantity);
    }

    public static boolean isEligibleExpiry(LocalDate expiryDate, LocalDate today) {
        return expiryDate != null && today != null && expiryDate.isAfter(today.plusDays(MINIMUM_EXPIRY_DAYS));
    }

    public static void validateRequestQuantity(int quantity, int requestableQuantity) {
        if (quantity <= 0)
            throw new IllegalArgumentException("Requested quantity must be greater than zero.");
        if (quantity > requestableQuantity) {
            throw new IllegalArgumentException(
                    "Requested quantity exceeds the available surplus for this batch (maximum " + requestableQuantity
                            + ").");
        }
    }

    public static void validateStockAfterTransfer(int usableQuantity, int reorderLevel, int quantity) {
        int surplus = calculateSurplus(usableQuantity, reorderLevel);
        validateRequestQuantity(quantity, surplus);
    }
}
