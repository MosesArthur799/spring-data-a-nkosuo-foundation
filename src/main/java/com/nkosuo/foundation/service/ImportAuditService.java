package com.nkosuo.foundation.service;

import com.nkosuo.foundation.model.ImportAudit;
import com.nkosuo.foundation.repository.ImportAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

// Always its own transaction, so the audit record survives when the import rolls back.
@Service
@Transactional(propagation = Propagation.REQUIRES_NEW)
public class ImportAuditService {

    private final ImportAuditRepository audits;

    public ImportAuditService(ImportAuditRepository audits) {
        this.audits = audits;
    }

    public Long recordStart(String batchRef, int rowCount) {
        return audits.save(ImportAudit.started(batchRef, rowCount)).getId();
    }

    public void recordSuccess(Long auditId) {
        findAudit(auditId).markSucceeded();
    }

    public void recordFailure(Long auditId, String reason) {
        findAudit(auditId).markFailed(reason);
    }

    private ImportAudit findAudit(Long auditId) {
        return audits.findById(auditId)
                .orElseThrow(() -> new IllegalStateException("No import audit " + auditId));
    }
}
