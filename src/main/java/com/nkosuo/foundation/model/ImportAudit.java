package com.nkosuo.foundation.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDateTime;

// The audit record of every import attempt.
@Entity
public class ImportAudit {

    private static final String STARTED = "STARTED";
    private static final String SUCCEEDED = "SUCCEEDED";
    private static final String FAILED = "FAILED";
    private static final int MAX_REASON_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String batchRef;
    private int rowCount;
    private String status;
    private LocalDateTime at;

    @Column(length = MAX_REASON_LENGTH)
    private String failureReason;

    protected ImportAudit() {
    }

    private ImportAudit(String batchRef, int rowCount, String status, LocalDateTime at) {
        this.batchRef = batchRef;
        this.rowCount = rowCount;
        this.status = status;
        this.at = at;
    }

    public static ImportAudit started(String batchRef, int rowCount) {
        return new ImportAudit(batchRef, rowCount, STARTED, LocalDateTime.now());
    }

    public void markSucceeded() {
        status = SUCCEEDED;
    }

    public void markFailed(String reason) {
        status = FAILED;
        failureReason = reason;
    }

    public Long getId() {
        return id;
    }

    public String getBatchRef() {
        return batchRef;
    }

    public int getRowCount() {
        return rowCount;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getStartedAt() {
        return at;
    }

    public String getFailureReason() {
        return failureReason;
    }
}
