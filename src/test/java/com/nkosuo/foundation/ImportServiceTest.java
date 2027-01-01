package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.dto.ImportRun;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.service.DonationBatchService;
import com.nkosuo.foundation.service.ImportAuditService;
import com.nkosuo.foundation.service.ImportService;
import java.util.List;
import org.junit.jupiter.api.Test;

class ImportServiceTest {

    private static final ImportRun RUN = new ImportRun(1L, "BATCH-1");
    private static final List<ImportRow> ROWS = List.of();

    private final ImportAuditService audits = mock(ImportAuditService.class);
    private final DonationBatchService donationBatches = mock(DonationBatchService.class);
    private final ImportService importer = new ImportService(audits, donationBatches);

    @Test
    void firstFailureIsReportedEvenWhenTheAuditFailsToo() throws ImportException {
        ImportException importFailure = new ImportException("bad row");
        IllegalStateException auditFailure = new IllegalStateException("audit is down");
        when(audits.recordStart("BATCH-1", ROWS.size())).thenReturn(RUN);
        doThrow(importFailure).when(donationBatches).saveAll(RUN, ROWS);
        doThrow(auditFailure).when(audits).recordFailure(eq(RUN), any());

        assertThatThrownBy(() -> importer.importBatch("BATCH-1", ROWS))
                .isSameAs(importFailure)
                .hasSuppressedException(auditFailure);
    }
}
