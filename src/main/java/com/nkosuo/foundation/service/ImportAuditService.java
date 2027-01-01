package com.nkosuo.foundation.service;

import com.nkosuo.foundation.model.ImportAudit;
import com.nkosuo.foundation.repository.ImportAuditRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ImportAuditService {

    private final ImportAuditRepository audits;

    public ImportAuditService(ImportAuditRepository audits) {
        this.audits = audits;
    }

    // Its own transaction, so the audit record survives when the import rolls back.
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Long recordStart(String batchRef, int rowCount) {
        return audits.save(ImportAudit.started(batchRef, rowCount)).getId();
    }

    // Must join the donations' transaction, so money is never saved without its success record.
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSuccess(Long auditId) {
        findAudit(auditId).markSucceeded();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(Long auditId, String reason) {
        findAudit(auditId).markFailed(reason);
    }

    private ImportAudit findAudit(Long auditId) {
        return audits.findById(auditId)
                .orElseThrow(() -> new IllegalStateException("No import audit " + auditId));
    }
}
