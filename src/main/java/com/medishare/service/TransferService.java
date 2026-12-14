package com.medishare.service;

import com.medishare.dao.TransferDAO;
import com.medishare.model.StockMovement;
import com.medishare.model.SurplusOffer;
import com.medishare.model.TransferRequest;
import com.medishare.model.TransferSummary;

import java.time.LocalDate;
import java.util.List;

/** Application-level operations and basic validation for redistribution. */
public class TransferService {
    private final TransferDAO transferDAO;

    public TransferService(TransferDAO transferDAO) {
        this.transferDAO = transferDAO;
    }

    public List<SurplusOffer> getAvailableSurplus(int destinationFacilityId) {
        return transferDAO.findAvailableSurplus(destinationFacilityId, LocalDate.now());
    }

    public int createRequest(int sourceFacilityId, int destinationFacilityId, int batchId,
                             int quantity, int requesterId) {
        if (quantity <= 0) throw new IllegalArgumentException("Requested quantity must be greater than zero.");
        return transferDAO.createRequest(sourceFacilityId, destinationFacilityId, batchId,
                quantity, requesterId, LocalDate.now());
    }

    public List<TransferRequest> getIncomingRequests(int facilityId) {
        return transferDAO.findIncomingRequests(facilityId);
    }

    public List<TransferRequest> getOutgoingRequests(int facilityId) {
        return transferDAO.findOutgoingRequests(facilityId);
    }

    public List<TransferRequest> getApprovedIncomingRequests(int facilityId) {
        return transferDAO.findApprovedIncomingRequests(facilityId);
    }

    public List<TransferRequest> getAllRequests() {
        return transferDAO.findAllRequests();
    }

    public List<TransferRequest> getTransferHistory(int facilityId) {
        return transferDAO.findFacilityTransferHistory(facilityId);
    }

    public List<StockMovement> getStockMovements(int facilityId) {
        return transferDAO.findStockMovements(facilityId);
    }

    public TransferSummary getSummary(Integer facilityId) {
        return transferDAO.getSummary(facilityId);
    }

    public void reviewRequest(int requestId, int facilityId, int reviewerId, boolean approve) {
        transferDAO.reviewRequest(requestId, facilityId, reviewerId, approve);
    }

    public void completeTransfer(int requestId, int facilityId, int performerId) {
        transferDAO.completeTransfer(requestId, facilityId, performerId, LocalDate.now());
    }
}
