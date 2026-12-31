package com.nkosuo.foundation.service;

import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.exception.ImportException;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class ImportService {

    private final ImportAuditService audits;
    private final DonationBatchService donationBatches;

    public ImportService(ImportAuditService audits, DonationBatchService donationBatches) {
        this.audits = audits;
        this.donationBatches = donationBatches;
    }

    // Not @Transactional: the audit record must be kept even when the donations roll back.
    public void importBatch(String batchRef, List<ImportRow> rows) throws ImportException {
        Long auditId = audits.recordStart(batchRef, rows.size());
        try {
            donationBatches.saveAll(rows);
        } catch (ImportException | RuntimeException e) {
            audits.recordFailure(auditId);
            throw e;
        }
        audits.recordSuccess(auditId);
    }
}
