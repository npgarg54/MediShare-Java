package com.medishare.ui;

import com.medishare.model.StockMovement;
import com.medishare.model.SurplusOffer;
import com.medishare.model.TransferRequest;
import com.medishare.model.TransferSummary;

import java.util.List;

public final class TransferTablePrinter {
    private TransferTablePrinter() { }

    public static void printSurplus(List<SurplusOffer> offers) {
        line();
        System.out.printf("%-4s %-24s %-23s %-14s %-13s %9s %8s %8s %12s%n",
                "NO.", "SOURCE FACILITY", "MEDICINE", "BATCH", "EXPIRY", "BATCH QTY", "USABLE", "SURPLUS", "REQUEST MAX");
        line();
        if (offers.isEmpty()) System.out.println("No eligible surplus batches are currently available.");
        for (int i = 0; i < offers.size(); i++) {
            SurplusOffer o = offers.get(i);
            System.out.printf("%-4d %-24s %-23s %-14s %-13s %9d %8d %8d %12d%n", i + 1,
                    crop(o.getSourceFacilityName(), 23), crop(o.getMedicineName() + " " + o.getStrength(), 22),
                    crop(o.getBatchNumber(), 13), o.getExpiryDate(), o.getBatchQuantity(), o.getUsableQuantity(),
                    o.getSurplusQuantity(), o.getRequestableQuantity());
        }
        line();
        System.out.println("Only batches expiring more than 60 days from today are listed.");
    }

    public static void printRequests(List<TransferRequest> requests) {
        line();
        System.out.printf("%-5s %-23s %-23s %-22s %-14s %7s %-11s %-19s%n",
                "ID", "SOURCE", "DESTINATION", "MEDICINE", "BATCH", "QTY", "STATUS", "REQUESTED AT");
        line();
        if (requests.isEmpty()) System.out.println("No transfer requests found.");
        for (TransferRequest r : requests) {
            String requestedAt = r.getRequestedAt() == null ? "" : r.getRequestedAt().toString().replace('T', ' ');
            System.out.printf("%-5d %-23s %-23s %-22s %-14s %7d %-11s %-19s%n", r.getRequestId(),
                    crop(r.getSourceFacilityName(), 22), crop(r.getDestinationFacilityName(), 22),
                    crop(r.getMedicineName() + " " + r.getStrength(), 21), crop(r.getBatchNumber(), 13),
                    r.getRequestedQuantity(), r.getStatus(), crop(requestedAt, 18));
        }
        line();
    }

    public static void printMovements(List<StockMovement> movements) {
        line();
        System.out.printf("%-5s %-6s %-23s %-14s %-14s %7s %-20s%n",
                "ID", "REQ", "MEDICINE", "BATCH", "TYPE", "QTY", "DATE / TIME");
        line();
        if (movements.isEmpty()) System.out.println("No stock movement records found.");
        for (StockMovement m : movements) {
            String date = m.getCreatedAt() == null ? "" : m.getCreatedAt().toString().replace('T', ' ');
            System.out.printf("%-5d %-6d %-23s %-14s %-14s %7d %-20s%n", m.getMovementId(), m.getRequestId(),
                    crop(m.getMedicineName(), 22), crop(m.getBatchNumber(), 13), m.getMovementType(),
                    m.getQuantity(), crop(date, 19));
        }
        line();
        for (StockMovement m : movements) {
            System.out.println("Request #" + m.getRequestId() + ": " + m.getSourceFacilityName()
                    + " -> " + m.getDestinationFacilityName() + ", expiry " + m.getExpiryDate());
        }
    }

    public static void printSummary(TransferSummary s) {
        System.out.println("\nREDISTRIBUTION SUMMARY");
        System.out.println("-".repeat(44));
        System.out.printf("Total requests       : %d%n", s.getTotalRequests());
        System.out.printf("Pending              : %d%n", s.getPendingRequests());
        System.out.printf("Approved             : %d%n", s.getApprovedRequests());
        System.out.printf("Rejected             : %d%n", s.getRejectedRequests());
        System.out.printf("Completed            : %d%n", s.getCompletedRequests());
        System.out.printf("Units redistributed  : %d%n", s.getUnitsRedistributed());
        System.out.println("-".repeat(44));
    }

    private static String crop(String value, int max) {
        if (value == null) return "";
        return value.length() <= max ? value : value.substring(0, max - 1) + "~";
    }

    private static void line() { System.out.println("-".repeat(142)); }
}
