package com.nkosuo.foundation.model;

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

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String batchRef;
    private int rowCount;
    private String status;
    private LocalDateTime at;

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

    public void markFailed() {
        status = FAILED;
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
}
