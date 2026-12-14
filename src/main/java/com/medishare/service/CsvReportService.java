package com.medishare.service;

import com.medishare.model.TransferRequest;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Writes a straightforward CSV transfer report using only the Java standard library. */
public class CsvReportService {
    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    public Path exportTransfers(List<TransferRequest> requests) {
        return exportTransfers(requests, Path.of("reports", "transfer_report.csv"));
    }

    public Path exportTransfers(List<TransferRequest> requests, Path file) {
        Path parent = file.toAbsolutePath().getParent();
        try {
            if (parent != null) Files.createDirectories(parent);
            try (BufferedWriter writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                writer.write("Request ID,Source Facility,Destination Facility,Medicine Code,Medicine,Strength,Batch Number,Expiry Date,Quantity,Status,Requested By,Reviewed By,Requested At,Reviewed At,Completed At");
                writer.newLine();
                for (TransferRequest request : requests) {
                    writeRow(writer, request);
                }
            }
            return file.toAbsolutePath();
        } catch (IOException ex) {
            throw new IllegalStateException("Unable to create CSV report: " + ex.getMessage(), ex);
        }
    }

    private void writeRow(BufferedWriter writer, TransferRequest r) throws IOException {
        String[] values = {
                Integer.toString(r.getRequestId()), r.getSourceFacilityName(), r.getDestinationFacilityName(),
                r.getMedicineCode(), r.getMedicineName(), r.getStrength(), r.getBatchNumber(),
                r.getExpiryDate().toString(), Integer.toString(r.getRequestedQuantity()), r.getStatus(),
                r.getRequesterName(), r.getReviewerName(), format(r.getRequestedAt()),
                format(r.getReviewedAt()), format(r.getCompletedAt())
        };
        for (int i = 0; i < values.length; i++) {
            if (i > 0) writer.write(',');
            writer.write(escape(values[i]));
        }
        writer.newLine();
    }

    public static String escape(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private String format(java.time.LocalDateTime value) {
        return value == null ? "" : DATE_TIME.format(value);
    }
}
