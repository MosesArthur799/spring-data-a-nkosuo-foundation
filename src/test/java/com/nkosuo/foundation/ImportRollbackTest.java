package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.model.ImportAudit;
import com.nkosuo.foundation.repository.DonationRepository;
import com.nkosuo.foundation.repository.ImportAuditRepository;
import com.nkosuo.foundation.service.ImportService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

// Not @Transactional: a test transaction would hide whether the import really rolled back.
@SpringBootTest
class ImportRollbackTest {

    private static final long DONOR_ID = 1L;
    private static final String NEW_REFERENCE = "ROLLBACK-1";
    private static final String ALREADY_IMPORTED_REFERENCE = "REF-1-2";

    @Autowired
    private ImportService importer;

    @Autowired
    private DonationRepository donations;

    @Autowired
    private ImportAuditRepository audits;

    @Test
    void failedImportLeavesNoDonationsBehind() {
        long donationsBefore = donations.count();

        importBatchWithRejectedRow("BATCH-BAD");

        assertThat(donations.count()).isEqualTo(donationsBefore);
    }

    @Test
    void failedImportKeepsAnAuditRecordMarkedFailed() {
        String batchRef = "BATCH-BAD-AUDIT";

        importBatchWithRejectedRow(batchRef);

        assertThat(audits.findAll())
                .filteredOn(audit -> batchRef.equals(audit.getBatchRef()))
                .extracting(ImportAudit::getStatus)
                .containsExactly("FAILED");
    }

    private void importBatchWithRejectedRow(String batchRef) {
        List<ImportRow> rows = List.of(
                new ImportRow(DONOR_ID, 50, NEW_REFERENCE),
                new ImportRow(DONOR_ID, 200, ALREADY_IMPORTED_REFERENCE));

        assertThatThrownBy(() -> importer.importBatch(batchRef, rows))
                .isInstanceOf(ImportException.class);
    }
}