package com.medishare.dao;

import com.medishare.exception.DataAccessException;
import com.medishare.model.StockMovement;
import com.medishare.model.SurplusOffer;
import com.medishare.model.TransferRequest;
import com.medishare.model.TransferSummary;
import com.medishare.service.TransferRules;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** JDBC operations for the final-phase redistribution workflow. */
public class TransferDAO {
    private static final String REQUEST_SELECT = "SELECT r.request_id, r.source_facility_id, sf.facility_name AS source_name, "
            + "r.destination_facility_id, df.facility_name AS destination_name, r.medicine_id, m.medicine_code, "
            + "m.generic_name, m.strength, r.batch_id, r.batch_number, r.expiry_date, r.requested_quantity, r.status, "
            + "rq.full_name AS requester_name, rv.full_name AS reviewer_name, r.requested_at, r.reviewed_at, r.completed_at "
            + "FROM transfer_requests r JOIN facilities sf ON sf.facility_id = r.source_facility_id "
            + "JOIN facilities df ON df.facility_id = r.destination_facility_id "
            + "JOIN medicines m ON m.medicine_id = r.medicine_id JOIN users rq ON rq.user_id = r.requested_by "
            + "LEFT JOIN users rv ON rv.user_id = r.reviewed_by ";

    public List<SurplusOffer> findAvailableSurplus(int destinationFacilityId, LocalDate today) {
        String sql = "SELECT f.facility_id, f.facility_name, m.medicine_id, m.medicine_code, m.generic_name, "
                + "m.strength, m.dosage_form, m.reorder_level, s.usable_quantity, b.batch_id, b.batch_number, "
                + "b.quantity AS batch_quantity, b.expiry_date "
                + "FROM facilities f JOIN inventory_batches b ON b.facility_id = f.facility_id "
                + "JOIN medicines m ON m.medicine_id = b.medicine_id "
                + "JOIN (SELECT facility_id, medicine_id, SUM(quantity) AS usable_quantity FROM inventory_batches "
                + "WHERE expiry_date >= ? GROUP BY facility_id, medicine_id) s "
                + "ON s.facility_id = f.facility_id AND s.medicine_id = m.medicine_id "
                + "WHERE f.is_active = TRUE AND m.is_active = TRUE AND f.facility_id <> ? "
                + "AND b.quantity > 0 AND b.expiry_date > ? AND s.usable_quantity > m.reorder_level "
                + "ORDER BY f.facility_name, m.generic_name, b.expiry_date";
        List<SurplusOffer> offers = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setDate(1, Date.valueOf(today));
            ps.setInt(2, destinationFacilityId);
            ps.setDate(3, Date.valueOf(today.plusDays(TransferRules.MINIMUM_EXPIRY_DAYS)));
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int usable = rs.getInt("usable_quantity");
                    int reorder = rs.getInt("reorder_level");
                    int surplus = TransferRules.calculateSurplus(usable, reorder);
                    int batchQuantity = rs.getInt("batch_quantity");
                    int requestable = TransferRules.calculateRequestableQuantity(batchQuantity, surplus);
                    if (requestable > 0) {
                        offers.add(new SurplusOffer(rs.getInt("facility_id"), rs.getString("facility_name"),
                                rs.getInt("medicine_id"), rs.getString("medicine_code"), rs.getString("generic_name"),
                                rs.getString("strength"), rs.getString("dosage_form"), reorder, usable, surplus,
                                rs.getInt("batch_id"), rs.getString("batch_number"), batchQuantity, requestable,
                                rs.getDate("expiry_date").toLocalDate()));
                    }
                }
            }
            return offers;
        } catch (SQLException ex) {
            throw new DataAccessException("Unable to retrieve medicine surplus from other facilities.", ex);
        }
    }

    public int createRequest(int sourceFacilityId, int destinationFacilityId, int batchId,
            int quantity, int requesterId, LocalDate today) {
        if (sourceFacilityId == destinationFacilityId) {
            throw new IllegalArgumentException("A facility cannot request stock from itself.");
        }
        String medicineLookup = "SELECT medicine_id FROM inventory_batches WHERE batch_id = ? AND facility_id = ?";
        String insertSql = "INSERT INTO transfer_requests (source_facility_id, destination_facility_id, medicine_id, "
                + "batch_id, batch_number, expiry_date, requested_quantity, status, requested_by) "
                + "SELECT b.facility_id, ?, b.medicine_id, b.batch_id, b.batch_number, b.expiry_date, ?, 'PENDING', ? "
                + "FROM inventory_batches b WHERE b.batch_id = ? AND b.facility_id = ?";

        try (Connection c = DatabaseConnection.getConnection()) {
            boolean oldAutoCommit = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                requireFacilityManager(c, requesterId, destinationFacilityId);
                lockActiveFacilities(c, sourceFacilityId, destinationFacilityId);

                int medicineId;
                try (PreparedStatement ps = c.prepareStatement(medicineLookup)) {
                    ps.setInt(1, batchId);
                    ps.setInt(2, sourceFacilityId);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (!rs.next())
                            throw new IllegalArgumentException(
                                    "The selected batch is not available at the chosen source facility.");
                        medicineId = rs.getInt("medicine_id");
                    }
                }
                MedicineStock medicine = lockMedicine(c, medicineId);
                if (!medicine.active)
                    throw new IllegalArgumentException("Inactive medicines cannot be requested for redistribution.");

                SourceStock source = lockSourceStock(c, sourceFacilityId, medicineId, batchId, today);
                if (!source.batchFound)
                    throw new IllegalArgumentException("The selected source batch no longer exists.");
                if (!TransferRules.isEligibleExpiry(source.batchExpiry, today)) {
                    throw new IllegalArgumentException(
                            "Only batches expiring more than 60 days from today can be requested.");
                }
                int surplus = TransferRules.calculateSurplus(source.usableQuantity, medicine.reorderLevel);
                int requestable = TransferRules.calculateRequestableQuantity(source.batchQuantity, surplus);
                TransferRules.validateRequestQuantity(quantity, requestable);

                int requestId;
                try (PreparedStatement ps = c.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, destinationFacilityId);
                    ps.setInt(2, quantity);
                    ps.setInt(3, requesterId);
                    ps.setInt(4, batchId);
                    ps.setInt(5, sourceFacilityId);
                    if (ps.executeUpdate() != 1)
                        throw new SQLException("Transfer request was not inserted.");
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next())
                            throw new SQLException("The database did not return a transfer request ID.");
                        requestId = keys.getInt(1);
                    }
                }
                c.commit();
                return requestId;
            } catch (SQLException | RuntimeException ex) {
                rollback(c, ex);
                if (ex instanceof RuntimeException runtime)
                    throw runtime;
                throw (SQLException) ex;
            } finally {
                c.setAutoCommit(oldAutoCommit);
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Unable to create the transfer request.", ex);
        }
    }

    public List<TransferRequest> findIncomingRequests(int facilityId) {
        return findRequests("WHERE r.source_facility_id = ?", facilityId);
    }

    public List<TransferRequest> findOutgoingRequests(int facilityId) {
        return findRequests("WHERE r.destination_facility_id = ?", facilityId);
    }

    public List<TransferRequest> findApprovedIncomingRequests(int facilityId) {
        return findRequests("WHERE r.source_facility_id = ? AND r.status = 'APPROVED'", facilityId);
    }

    public List<TransferRequest> findAllRequests() {
        return findRequests("");
    }

    public List<TransferRequest> findFacilityTransferHistory(int facilityId) {
        return findRequests("WHERE (r.source_facility_id = ? OR r.destination_facility_id = ?)", facilityId,
                facilityId);
    }

    private List<TransferRequest> findRequests(String where, Integer... values) {
        String sql = REQUEST_SELECT + where + " ORDER BY r.requested_at DESC, r.request_id DESC";
        List<TransferRequest> requests = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < values.length; i++)
                ps.setInt(i + 1, values[i]);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    requests.add(mapRequest(rs));
            }
            return requests;
        } catch (SQLException ex) {
            throw new DataAccessException("Unable to retrieve transfer requests.", ex);
        }
    }

    public boolean reviewRequest(int requestId, int sourceFacilityId, int reviewerId, boolean approve) {
        String sql = "UPDATE transfer_requests SET status = ?, reviewed_by = ?, reviewed_at = CURRENT_TIMESTAMP "
                + "WHERE request_id = ? AND source_facility_id = ? AND status = 'PENDING' "
                + "AND EXISTS (SELECT 1 FROM users u JOIN facilities f ON f.facility_id = u.facility_id "
                + "WHERE u.user_id = ? AND u.facility_id = ? AND u.role = 'FACILITY_MANAGER' "
                + "AND u.is_active = TRUE AND f.is_active = TRUE)";
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setString(1, approve ? "APPROVED" : "REJECTED");
            ps.setInt(2, reviewerId);
            ps.setInt(3, requestId);
            ps.setInt(4, sourceFacilityId);
            ps.setInt(5, reviewerId);
            ps.setInt(6, sourceFacilityId);
            if (ps.executeUpdate() == 1)
                return true;
            throw new IllegalArgumentException(
                    "Request not found, not assigned to your facility, or no longer pending.");
        } catch (SQLException ex) {
            throw new DataAccessException("Unable to review the transfer request.", ex);
        }
    }

    public void completeTransfer(int requestId, int sourceFacilityId, int performerId, LocalDate today) {
        try (Connection c = DatabaseConnection.getConnection()) {
            boolean oldAutoCommit = c.getAutoCommit();
            c.setAutoCommit(false);
            try {
                LockedRequest request = lockRequest(c, requestId);
                if (request == null)
                    throw new IllegalArgumentException("Transfer request was not found.");
                if (request.sourceFacilityId != sourceFacilityId)
                    throw new IllegalArgumentException("You can complete only transfers supplied by your facility.");
                if (!"APPROVED".equals(request.status))
                    throw new IllegalArgumentException("Only approved requests can be completed.");

                requireFacilityManager(c, performerId, sourceFacilityId);
                lockActiveFacilities(c, request.sourceFacilityId, request.destinationFacilityId);
                MedicineStock medicine = lockMedicine(c, request.medicineId);
                if (!medicine.active)
                    throw new IllegalArgumentException("The medicine is inactive and cannot be transferred.");

                SourceStock source = lockSourceStock(c, request.sourceFacilityId, request.medicineId, request.batchId,
                        today);
                if (!source.batchFound)
                    throw new IllegalArgumentException("The original source batch no longer exists.");
                if (!TransferRules.isEligibleExpiry(source.batchExpiry, today)) {
                    throw new IllegalArgumentException(
                            "The selected batch is no longer eligible because it expires within 60 days.");
                }
                TransferRules.validateStockAfterTransfer(source.usableQuantity, medicine.reorderLevel,
                        request.quantity);
                if (request.quantity > source.batchQuantity) {
                    throw new IllegalArgumentException(
                            "The selected batch no longer has enough units. Current quantity: " + source.batchQuantity
                                    + ".");
                }

                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE inventory_batches SET quantity = quantity - ? WHERE batch_id = ? AND quantity >= ?")) {
                    ps.setInt(1, request.quantity);
                    ps.setInt(2, request.batchId);
                    ps.setInt(3, request.quantity);
                    if (ps.executeUpdate() != 1)
                        throw new SQLException("Source stock changed during completion. Please retry.");
                }

                addOrIncreaseDestinationBatch(c, request, source.batchExpiry, today);
                insertMovement(c, request, request.sourceFacilityId, "TRANSFER_OUT", performerId, source.batchExpiry);
                insertMovement(c, request, request.destinationFacilityId, "TRANSFER_IN", performerId,
                        source.batchExpiry);

                try (PreparedStatement ps = c.prepareStatement(
                        "UPDATE transfer_requests SET status = 'COMPLETED', completed_at = CURRENT_TIMESTAMP "
                                + "WHERE request_id = ? AND status = 'APPROVED'")) {
                    ps.setInt(1, requestId);
                    if (ps.executeUpdate() != 1)
                        throw new SQLException("Request status changed during completion. Please retry.");
                }
                c.commit();
            } catch (SQLException | RuntimeException ex) {
                rollback(c, ex);
                if (ex instanceof RuntimeException runtime)
                    throw runtime;
                throw (SQLException) ex;
            } finally {
                c.setAutoCommit(oldAutoCommit);
            }
        } catch (SQLException ex) {
            throw new DataAccessException(
                    "Transfer could not be completed; no inventory changes were committed. " + ex.getMessage(), ex);
        }
    }

    public List<StockMovement> findStockMovements(int facilityId) {
        String sql = "SELECT sm.movement_id, sm.transfer_request_id, m.generic_name, m.strength, sm.batch_number, "
                + "sm.expiry_date, sm.movement_type, sm.quantity, sf.facility_name AS source_name, "
                + "df.facility_name AS destination_name, sm.created_at "
                + "FROM stock_movements sm JOIN transfer_requests r ON r.request_id = sm.transfer_request_id "
                + "JOIN medicines m ON m.medicine_id = sm.medicine_id "
                + "JOIN facilities sf ON sf.facility_id = r.source_facility_id "
                + "JOIN facilities df ON df.facility_id = r.destination_facility_id "
                + "WHERE sm.facility_id = ? ORDER BY sm.created_at DESC, sm.movement_id DESC";
        List<StockMovement> movements = new ArrayList<>();
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    movements.add(new StockMovement(rs.getInt("movement_id"),
                            rs.getInt("transfer_request_id"),
                            rs.getString("generic_name") + " " + rs.getString("strength"),
                            rs.getString("batch_number"), rs.getDate("expiry_date").toLocalDate(),
                            rs.getString("movement_type"), rs.getInt("quantity"), rs.getString("source_name"),
                            rs.getString("destination_name"), toLocalDateTime(rs.getTimestamp("created_at"))));
            }
            return movements;
        } catch (SQLException ex) {
            throw new DataAccessException("Unable to retrieve stock movement history.", ex);
        }
    }

    public TransferSummary getSummary(Integer facilityId) {
        String where = facilityId == null ? "" : " WHERE source_facility_id = ? OR destination_facility_id = ?";
        String sql = "SELECT COUNT(*) AS total_requests, "
                + "SUM(CASE WHEN status = 'PENDING' THEN 1 ELSE 0 END) AS pending_requests, "
                + "SUM(CASE WHEN status = 'APPROVED' THEN 1 ELSE 0 END) AS approved_requests, "
                + "SUM(CASE WHEN status = 'REJECTED' THEN 1 ELSE 0 END) AS rejected_requests, "
                + "SUM(CASE WHEN status = 'COMPLETED' THEN 1 ELSE 0 END) AS completed_requests, "
                + "SUM(CASE WHEN status = 'COMPLETED' THEN requested_quantity ELSE 0 END) AS units_redistributed "
                + "FROM transfer_requests" + where;
        try (Connection c = DatabaseConnection.getConnection(); PreparedStatement ps = c.prepareStatement(sql)) {
            if (facilityId != null) {
                ps.setInt(1, facilityId);
                ps.setInt(2, facilityId);
            }
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new TransferSummary(rs.getInt("total_requests"), rs.getInt("pending_requests"),
                        rs.getInt("approved_requests"), rs.getInt("rejected_requests"),
                        rs.getInt("completed_requests"), rs.getLong("units_redistributed"));
            }
        } catch (SQLException ex) {
            throw new DataAccessException("Unable to calculate the redistribution summary.", ex);
        }
    }

    private LockedRequest lockRequest(Connection c, int requestId) throws SQLException {
        String sql = "SELECT request_id, source_facility_id, destination_facility_id, medicine_id, batch_id, "
                + "batch_number, requested_quantity, status FROM transfer_requests WHERE request_id = ? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, requestId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    return null;
                return new LockedRequest(rs.getInt("request_id"), rs.getInt("source_facility_id"),
                        rs.getInt("destination_facility_id"), rs.getInt("medicine_id"), rs.getInt("batch_id"),
                        rs.getString("batch_number"), rs.getInt("requested_quantity"), rs.getString("status"));
            }
        }
    }

    private void requireFacilityManager(Connection c, int userId, int facilityId) throws SQLException {
        String sql = "SELECT 1 FROM users WHERE user_id = ? AND facility_id = ? "
                + "AND role = 'FACILITY_MANAGER' AND is_active = TRUE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setInt(2, facilityId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new IllegalArgumentException("The signed-in user is not an active manager of this facility.");
            }
        }
    }

    private void lockActiveFacilities(Connection c, int sourceFacilityId, int destinationFacilityId)
            throws SQLException {
        String sql = "SELECT facility_id, is_active FROM facilities WHERE facility_id IN (?, ?) ORDER BY facility_id FOR UPDATE";
        int found = 0;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, sourceFacilityId);
            ps.setInt(2, destinationFacilityId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    found++;
                    if (!rs.getBoolean("is_active"))
                        throw new IllegalArgumentException("Both facilities must remain active to transfer medicine.");
                }
            }
        }
        if (found != 2)
            throw new IllegalArgumentException("The source and destination facilities must both exist.");
    }

    private MedicineStock lockMedicine(Connection c, int medicineId) throws SQLException {
        String sql = "SELECT reorder_level, is_active FROM medicines WHERE medicine_id = ? FOR UPDATE";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, medicineId);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next())
                    throw new IllegalArgumentException("Medicine record was not found.");
                return new MedicineStock(rs.getInt("reorder_level"), rs.getBoolean("is_active"));
            }
        }
    }

    private SourceStock lockSourceStock(Connection c, int facilityId, int medicineId,
            int selectedBatchId, LocalDate today) throws SQLException {
        String sql = "SELECT batch_id, quantity, expiry_date FROM inventory_batches "
                + "WHERE facility_id = ? AND medicine_id = ? ORDER BY batch_id FOR UPDATE";
        int usableQuantity = 0;
        int selectedQuantity = 0;
        LocalDate selectedExpiry = null;
        boolean selectedFound = false;
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, facilityId);
            ps.setInt(2, medicineId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    int batchId = rs.getInt("batch_id");
                    int quantity = rs.getInt("quantity");
                    LocalDate expiry = rs.getDate("expiry_date").toLocalDate();
                    if (!expiry.isBefore(today))
                        usableQuantity += quantity;
                    if (batchId == selectedBatchId) {
                        selectedFound = true;
                        selectedQuantity = quantity;
                        selectedExpiry = expiry;
                    }
                }
            }
        }
        return new SourceStock(usableQuantity, selectedQuantity, selectedExpiry, selectedFound);
    }

    private void addOrIncreaseDestinationBatch(Connection c, LockedRequest request,
            LocalDate expiryDate, LocalDate today) throws SQLException {
        String findSql = "SELECT batch_id, expiry_date FROM inventory_batches WHERE facility_id = ? "
                + "AND medicine_id = ? AND batch_number = ? FOR UPDATE";
        Integer destinationBatchId = null;
        try (PreparedStatement ps = c.prepareStatement(findSql)) {
            ps.setInt(1, request.destinationFacilityId);
            ps.setInt(2, request.medicineId);
            ps.setString(3, request.batchNumber);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    destinationBatchId = rs.getInt("batch_id");
                    LocalDate existingExpiry = rs.getDate("expiry_date").toLocalDate();
                    if (!existingExpiry.equals(expiryDate)) {
                        throw new IllegalArgumentException(
                                "The receiving facility already has this batch number with a different expiry date.");
                    }
                }
            }
        }
        if (destinationBatchId != null) {
            try (PreparedStatement ps = c.prepareStatement(
                    "UPDATE inventory_batches SET quantity = quantity + ? WHERE batch_id = ?")) {
                ps.setInt(1, request.quantity);
                ps.setInt(2, destinationBatchId);
                if (ps.executeUpdate() != 1)
                    throw new SQLException("Unable to increase the receiving facility's batch quantity.");
            }
        } else {
            String insert = "INSERT INTO inventory_batches (facility_id, medicine_id, batch_number, quantity, expiry_date, received_date) "
                    + "VALUES (?, ?, ?, ?, ?, ?)";
            try (PreparedStatement ps = c.prepareStatement(insert)) {
                ps.setInt(1, request.destinationFacilityId);
                ps.setInt(2, request.medicineId);
                ps.setString(3, request.batchNumber);
                ps.setInt(4, request.quantity);
                ps.setDate(5, Date.valueOf(expiryDate));
                ps.setDate(6, Date.valueOf(today));
                ps.executeUpdate();
            }
        }
    }

    private void insertMovement(Connection c, LockedRequest request, int facilityId,
            String movementType, int performerId, LocalDate expiryDate) throws SQLException {
        String sql = "INSERT INTO stock_movements (transfer_request_id, facility_id, medicine_id, batch_number, "
                + "expiry_date, movement_type, quantity, performed_by) VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = c.prepareStatement(sql)) {
            ps.setInt(1, request.requestId);
            ps.setInt(2, facilityId);
            ps.setInt(3, request.medicineId);
            ps.setString(4, request.batchNumber);
            ps.setDate(5, Date.valueOf(expiryDate));
            ps.setString(6, movementType);
            ps.setInt(7, request.quantity);
            ps.setInt(8, performerId);
            ps.executeUpdate();
        }
    }

    private TransferRequest mapRequest(ResultSet rs) throws SQLException {
        return new TransferRequest(rs.getInt("request_id"), rs.getInt("source_facility_id"),
                rs.getString("source_name"), rs.getInt("destination_facility_id"),
                rs.getString("destination_name"), rs.getInt("medicine_id"), rs.getString("medicine_code"),
                rs.getString("generic_name"), rs.getString("strength"), rs.getInt("batch_id"),
                rs.getString("batch_number"), rs.getDate("expiry_date").toLocalDate(),
                rs.getInt("requested_quantity"), rs.getString("status"), rs.getString("requester_name"),
                rs.getString("reviewer_name"), toLocalDateTime(rs.getTimestamp("requested_at")),
                toLocalDateTime(rs.getTimestamp("reviewed_at")), toLocalDateTime(rs.getTimestamp("completed_at")));
    }

    private LocalDateTime toLocalDateTime(Timestamp value) {
        return value == null ? null : value.toLocalDateTime();
    }

    private void rollback(Connection c, Exception original) {
        try {
            c.rollback();
        } catch (SQLException rollbackError) {
            original.addSuppressed(rollbackError);
        }
    }

    private record LockedRequest(int requestId, int sourceFacilityId, int destinationFacilityId,
            int medicineId, int batchId, String batchNumber,
            int quantity, String status) {
    }

    private record MedicineStock(int reorderLevel, boolean active) {
    }

    private record SourceStock(int usableQuantity, int batchQuantity, LocalDate batchExpiry, boolean batchFound) {
    }
}
