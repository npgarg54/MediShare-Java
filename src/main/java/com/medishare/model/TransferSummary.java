package com.medishare.model;

public class TransferSummary {
    private final int totalRequests;
    private final int pendingRequests;
    private final int approvedRequests;
    private final int rejectedRequests;
    private final int completedRequests;
    private final long unitsRedistributed;

    public TransferSummary(int totalRequests, int pendingRequests, int approvedRequests,
                           int rejectedRequests, int completedRequests, long unitsRedistributed) {
        this.totalRequests = totalRequests;
        this.pendingRequests = pendingRequests;
        this.approvedRequests = approvedRequests;
        this.rejectedRequests = rejectedRequests;
        this.completedRequests = completedRequests;
        this.unitsRedistributed = unitsRedistributed;
    }

    public int getTotalRequests() { return totalRequests; }
    public int getPendingRequests() { return pendingRequests; }
    public int getApprovedRequests() { return approvedRequests; }
    public int getRejectedRequests() { return rejectedRequests; }
    public int getCompletedRequests() { return completedRequests; }
    public long getUnitsRedistributed() { return unitsRedistributed; }
}
