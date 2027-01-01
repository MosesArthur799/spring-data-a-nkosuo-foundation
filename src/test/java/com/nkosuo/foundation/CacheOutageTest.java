package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;

import com.nkosuo.foundation.dto.DonorTotal;
import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.service.DashboardService;
import com.nkosuo.foundation.service.ImportService;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;

// Nothing listens on port 1, so every call to Redis fails as it would in an outage.
@SpringBootTest(properties = {
    "spring.cache.type=redis",
    "spring.data.redis.port=1",
    "spring.datasource.url=jdbc:h2:mem:cache-outage;DB_CLOSE_DELAY=-1"
})
@ExtendWith(OutputCaptureExtension.class)
class CacheOutageTest {

    private static final long DONOR_ID = 2L;
    private static final String DONOR_NAME = "Bediako Fund 1";

    @Autowired
    private DashboardService dashboard;

    @Autowired
    private ImportService importer;

    @Test
    void dashboardStillAnswers() {
        assertThat(dashboard.summary()).isNotEmpty();
    }

    @Test
    void savedImportIsNotReportedAsFailed() {
        assertThatCode(() -> importer.importBatch("BATCH-OUTAGE-1", rowWith("OUTAGE-1")))
                .doesNotThrowAnyException();
    }

    @Test
    void importStillShowsWhenTheWipeFails(CapturedOutput output) throws ImportException {
        long donationsBefore = donationCount();

        importer.importBatch("BATCH-OUTAGE-2", rowWith("OUTAGE-2"));

        assertThat(donationCount()).isEqualTo(donationsBefore + 1);
        assertThat(output.getAll()).contains("Cache 'dashboard' failed");
    }

    private long donationCount() {
        return dashboard.summary().stream()
                .filter(donor -> DONOR_NAME.equals(donor.donorName()))
                .mapToLong(DonorTotal::donationCount)
                .sum();
    }

    private List<ImportRow> rowWith(String reference) {
        return List.of(new ImportRow(DONOR_ID, 50, reference));
    }
}
