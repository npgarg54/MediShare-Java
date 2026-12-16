package com.medishare;

import com.medishare.exception.LogoutRequestedException;
import com.medishare.exception.OperationCancelledException;
import com.medishare.model.InventoryBatch;
import com.medishare.model.TransferRequest;
import com.medishare.service.AlertService;
import com.medishare.service.InventoryRules;
import com.medishare.service.TransferRules;
import com.medishare.service.CsvReportService;
import com.medishare.ui.InputHelper;
import com.medishare.util.MedicineInputRules;
import com.medishare.util.PasswordUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

/** Dependency-free checks for the core rules and console navigation. */
public class AppSelfTest {
    public static void main(String[] args) throws Exception {
        int passed = 0;
        String encoded = PasswordUtil.hash("demo123");
        check(PasswordUtil.verify("demo123", encoded), "password hash verifies");
        passed++;
        check(!PasswordUtil.verify("wrong", encoded), "incorrect password is rejected");
        passed++;

        LocalDate today = LocalDate.of(2026, 11, 24);
        check(InventoryRules.isExpired(today.minusDays(1), today), "yesterday is expired");
        passed++;
        check(!InventoryRules.isExpired(today, today), "today is not expired");
        passed++;
        check(InventoryRules.isNearExpiry(today, today, 60), "today is inside warning window");
        passed++;
        check(InventoryRules.isNearExpiry(today.plusDays(60), today, 60), "day 60 is inside warning window");
        passed++;
        check(!InventoryRules.isNearExpiry(today.plusDays(61), today, 60), "day 61 is outside warning window");
        passed++;

        InventoryRules.validateQuantity(0);
        boolean rejectedNegative = false;
        try {
            InventoryRules.validateQuantity(-1);
        } catch (RuntimeException ex) {
            rejectedNegative = true;
        }
        check(rejectedNegative, "negative quantity is rejected");
        passed++;

        InventoryBatch later = batch(1, today.plusDays(40));
        InventoryBatch sooner = batch(2, today.plusDays(8));
        List<InventoryBatch> sorted = new AlertService().getNearExpiryBatches(List.of(later, sooner), today, 60);
        check(sorted.get(0).getBatchId() == 2, "expiry alerts sort earliest expiry first");
        passed++;

        check("MED010".equals(MedicineInputRules.normalizeCode(" med 010 ")),
                "medicine codes normalize to uppercase and remove spaces");
        passed++;
        check("Paracetamol".equals(MedicineInputRules.normalizeTitle("pArAcEtAmOl")),
                "medicine names normalize to title case");
        passed++;
        check("Oral Rehydration Salts".equals(MedicineInputRules.normalizeTitle(" oral   rehydration salts ")),
                "multiple spaces collapse and each word is capitalized");
        passed++;
        check("BATCH-2026A".equals(MedicineInputRules.normalizeBatchNumber(" batch-2026a ")),
                "batch numbers normalize to uppercase");
        passed++;
        check("500 mg".equals(MedicineInputRules.normalizeStrength("500 MG")), "strength unit is standardized");
        passed++;
        check("500 mg".equals(MedicineInputRules.normalizeStrength("500mg")), "strength spacing is standardized");
        passed++;
        check("100 mg/5 mL".equals(MedicineInputRules.normalizeStrength("100 mg / 5 ml")),
                "compound strength formats normalize correctly");
        passed++;
        check("2 mg/mL".equals(MedicineInputRules.normalizeStrength("2mg/ml")),
                "per-volume strength formats are accepted");
        passed++;
        check("0.9%".equals(MedicineInputRules.normalizeStrength("0.9%")), "percentage strengths are accepted");
        passed++;
        check("Not specified".equals(MedicineInputRules.normalizeStrength("not specified")),
                "non-numeric specifications use the controlled phrase");
        passed++;
        boolean rejectedUnitless = false;
        try {
            MedicineInputRules.normalizeStrength("500");
        } catch (RuntimeException ex) {
            rejectedUnitless = true;
        }
        check(rejectedUnitless, "unitless medicine strength is rejected");
        passed++;
        check("Tablet".equals(MedicineInputRules.normalizeDosageForm("tablet")),
                "dosage forms normalize to a catalogue value");
        passed++;
        check("Suppository".equals(MedicineInputRules.normalizeDosageForm("suppository")),
                "Other dosage forms can be entered with consistent casing");
        passed++;

        boolean cancelled = false;
        try {
            new InputHelper(new Scanner(":cancel\n")).readRequired("test: ");
        } catch (OperationCancelledException ex) {
            cancelled = true;
        }
        check(cancelled, ":cancel exits a current input prompt");
        passed++;
        boolean logout = false;
        try {
            new InputHelper(new Scanner(":logout\n")).readRequired("test: ");
        } catch (LogoutRequestedException ex) {
            logout = true;
        }
        check(logout, ":logout is recognized at an input prompt");
        passed++;
        boolean cancelledNumber = false;
        try {
            new InputHelper(new Scanner(":cancel\n")).readInt("test: ", 1, 4);
        } catch (OperationCancelledException ex) {
            cancelledNumber = true;
        }
        check(cancelledNumber, ":cancel works during numeric prompts");
        passed++;
        boolean logoutDate = false;
        try {
            new InputHelper(new Scanner(":logout\n")).readDate("test: ");
        } catch (LogoutRequestedException ex) {
            logoutDate = true;
        }
        check(logoutDate, ":logout works during date prompts");
        passed++;

        check(TransferRules.calculateSurplus(60, 25) == 35, "surplus is usable stock minus reorder level");
        passed++;
        check(TransferRules.calculateSurplus(12, 25) == 0, "no surplus is shown below the reorder level");
        passed++;
        check(TransferRules.calculateRequestableQuantity(20, 35) == 20,
                "requestable quantity cannot exceed the selected batch");
        passed++;
        check(TransferRules.calculateRequestableQuantity(50, 35) == 35,
                "requestable quantity cannot exceed facility surplus");
        passed++;
        check(TransferRules.isEligibleExpiry(today.plusDays(61), today),
                "batch expiring after day 60 is transfer eligible");
        passed++;
        check(!TransferRules.isEligibleExpiry(today.plusDays(60), today),
                "batch expiring on day 60 is excluded from transfers");
        passed++;
        check(!TransferRules.isEligibleExpiry(today.minusDays(1), today), "expired batch is not transfer eligible");
        passed++;
        TransferRules.validateRequestQuantity(15, 35);
        boolean rejectedZeroRequest = false;
        try {
            TransferRules.validateRequestQuantity(0, 35);
        } catch (RuntimeException ex) {
            rejectedZeroRequest = true;
        }
        check(rejectedZeroRequest, "zero transfer quantity is rejected");
        passed++;
        boolean rejectedExcessRequest = false;
        try {
            TransferRules.validateRequestQuantity(36, 35);
        } catch (RuntimeException ex) {
            rejectedExcessRequest = true;
        }
        check(rejectedExcessRequest, "transfer quantity above surplus is rejected");
        passed++;
        TransferRules.validateStockAfterTransfer(60, 25, 35);
        boolean preservesReorder = false;
        try {
            TransferRules.validateStockAfterTransfer(60, 25, 36);
        } catch (RuntimeException ex) {
            preservesReorder = true;
        }
        check(preservesReorder, "transfer cannot reduce usable source stock below reorder level");
        passed++;
        check("\"Clinic, West\"".equals(CsvReportService.escape("Clinic, West")), "CSV values with commas are quoted");
        passed++;
        check("\"Medicine \"\"A\"\"\"".equals(CsvReportService.escape("Medicine \"A\"")),
                "CSV embedded quotes are escaped");
        passed++;
        check("\"\"".equals(CsvReportService.escape(null)), "null CSV values become empty fields");
        passed++;
        TransferRequest sample = new TransferRequest(1, 1, "Source, North", 2, "Destination \"A\"",
                1, "MED001", "Paracetamol", "500 mg", 4, "BATCH-1", today.plusDays(180),
                15, "COMPLETED", "Requester", "Reviewer", LocalDateTime.of(2026, 11, 24, 10, 30),
                LocalDateTime.of(2026, 11, 24, 11, 0), LocalDateTime.of(2026, 11, 24, 11, 15));
        Path testDirectory = Files.createTempDirectory("medishare-csv-test");
        Path report = new CsvReportService().exportTransfers(List.of(sample), testDirectory.resolve("report.csv"));
        String csv = Files.readString(report);
        check(csv.contains("\"Source, North\"") && csv.contains("Destination \"\"A\"\""),
                "CSV export writes a row and safely quotes facility names");
        passed++;
        Files.deleteIfExists(report);
        Files.deleteIfExists(testDirectory);

        System.out.println("MediShare Final Phase v1.0 self-test: " + passed + "/" + passed + " checks passed.");
    }

    private static InventoryBatch batch(int id, LocalDate expiry) {
        return new InventoryBatch(id, 1, 1, "MED001", "Paracetamol", "500 mg", "Tablet",
                "BATCH-" + id, 10, 20, expiry, LocalDate.of(2026, 1, 1));
    }

    private static void check(boolean condition, String description) {
        if (!condition)
            throw new AssertionError("FAILED: " + description);
        System.out.println("[PASS] " + description);
    }
}
