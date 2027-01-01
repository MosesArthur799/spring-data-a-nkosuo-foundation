package com.nkosuo.foundation.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import java.time.LocalDateTime;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

// The audit record of every import attempt.
@Entity
@EntityListeners(AuditingEntityListener.class)
public class ImportAudit {

    private static final String STARTED = "STARTED";
    private static final String SUCCEEDED = "SUCCEEDED";
    private static final String FAILED = "FAILED";
    private static final int MAX_REASON_LENGTH = 500;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String batchRef;

    private int rowCount;

    @Column(nullable = false)
    private String status;

    @Column(nullable = false, updatable = false)
    private LocalDateTime startedAt;

    @CreatedBy
    @Column(nullable = false, updatable = false)
    private String importedBy;

    @Column(length = MAX_REASON_LENGTH)
    private String failureReason;

    protected ImportAudit() {
    }

    private ImportAudit(String batchRef, int rowCount, String status, LocalDateTime startedAt) {
        this.batchRef = batchRef;
        this.rowCount = rowCount;
        this.status = status;
        this.startedAt = startedAt;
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
        return startedAt;
    }

    public String getImportedBy() {
        return importedBy;
    }

    public String getFailureReason() {
        return failureReason;
    }
}
