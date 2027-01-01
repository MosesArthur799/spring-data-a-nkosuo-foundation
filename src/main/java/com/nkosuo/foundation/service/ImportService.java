package com.nkosuo.foundation.service;

import static com.nkosuo.foundation.config.CacheConfig.DASHBOARD_CACHE;

import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.dto.ImportRun;
import com.nkosuo.foundation.exception.ImportException;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

@Service
public class ImportService {

    private static final Logger LOG = LoggerFactory.getLogger(ImportService.class);
    private static final String UNEXPECTED_ERROR_MESSAGE =
            "Unexpected error. Ask support to check the application log.";

    private final ImportAuditService audits;
    private final DonationBatchService donationBatches;

    public ImportService(ImportAuditService audits, DonationBatchService donationBatches) {
        this.audits = audits;
        this.donationBatches = donationBatches;
    }

    // Not @Transactional: the audit record must be kept even when the donations roll back.
    // Evicts only after the donations have committed, and never when the import fails.
    @CacheEvict(cacheNames = DASHBOARD_CACHE, allEntries = true)
    public void importBatch(String batchRef, List<ImportRow> rows) throws ImportException {
        ImportRun run = audits.recordStart(batchRef, rows.size());
        try {
            donationBatches.saveAll(run, rows);
        } catch (ImportException e) {
            LOG.warn("Import {} was rejected: {}", batchRef, e.getMessage());
            LOG.debug("Why import {} was rejected", batchRef, e);
            recordFailure(run, e.getMessage(), e);
            throw e;
        } catch (RuntimeException e) {
            LOG.error("Import {} failed unexpectedly", batchRef, e);
            recordFailure(run, UNEXPECTED_ERROR_MESSAGE, e);
            throw e;
        }
    }

    // The caller must see why the import failed, even if the audit cannot be updated as well.
    private void recordFailure(ImportRun run, String reason, Exception importFailure) {
        try {
            audits.recordFailure(run, reason);
        } catch (RuntimeException auditFailure) {
            LOG.error("Import {} could not be marked as failed", run.batchRef(), auditFailure);
            importFailure.addSuppressed(auditFailure);
        }
    }
}
