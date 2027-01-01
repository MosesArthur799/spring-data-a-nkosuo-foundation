package com.nkosuo.foundation.service;

import com.nkosuo.foundation.dto.ImportRun;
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
    public ImportRun recordStart(String batchRef, int rowCount) {
        ImportAudit audit = audits.save(ImportAudit.started(batchRef, rowCount));
        return new ImportRun(audit.getId(), batchRef);
    }

    // Must join the donations' transaction, so money is never saved without its success record.
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSuccess(ImportRun run) {
        findAudit(run).markSucceeded();
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordFailure(ImportRun run, String reason) {
        findAudit(run).markFailed(reason);
    }

    private ImportAudit findAudit(ImportRun run) {
        return audits.findById(run.auditId())
                .orElseThrow(() -> new IllegalStateException("Import " + run.batchRef()
                        + " has no audit record with id " + run.auditId()));
    }
}
