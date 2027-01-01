package com.nkosuo.foundation.bootstrap;

import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.service.DashboardService;
import com.nkosuo.foundation.service.ImportService;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

// Run with:  mvn spring-boot:run "-Dspring-boot.run.profiles=staging"
// This reproduces what failed in staging. Watch the SQL log while it runs.
@Component
@Profile("staging")
@Order(2)
public class StagingSimulation implements CommandLineRunner {

    private static final Logger LOG = LoggerFactory.getLogger(StagingSimulation.class);
    private static final long DONOR_ID = 1L;
    private static final String BATCH_REF = "BATCH-RERUN";
    private static final List<ImportRow> ROWS_WITH_A_REPEAT = List.of(
            new ImportRow(DONOR_ID, 50, "NEW-1"),
            new ImportRow(DONOR_ID, 200, "REF-1-2"),
            new ImportRow(DONOR_ID, 75, "NEW-2"));

    private final DashboardService dashboard;
    private final ImportService importer;

    public StagingSimulation(DashboardService dashboard, ImportService importer) {
        this.dashboard = dashboard;
        this.importer = importer;
    }

    @Override
    public void run(String... args) {
        refreshDashboard();
        importBatchWithARepeat();
        LOG.info("=== now check the database: how many rows from {} persisted, "
                + "and is there an audit record for it? ===", BATCH_REF);
    }

    private void refreshDashboard() {
        LOG.info("=== staging: one dashboard refresh (watch the SQL log) ===");
        LOG.info("{} dashboard lines", dashboard.summary().size());
    }

    private void importBatchWithARepeat() {
        LOG.info("=== staging: import a batch that repeats an earlier row ===");
        try {
            importer.importBatch(BATCH_REF, ROWS_WITH_A_REPEAT);
        } catch (ImportException e) {
            LOG.info("import failed, as this simulation expects: {}", e.getMessage());
        }
    }
}
