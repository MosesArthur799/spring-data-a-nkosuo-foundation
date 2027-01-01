package com.nkosuo.foundation;
import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.model.Donor;
import com.nkosuo.foundation.repository.DonorRepository;
import com.nkosuo.foundation.service.DashboardService;
import com.nkosuo.foundation.service.ImportService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

// The tests the team runs. They pass. Staging is another matter.
@SpringBootTest
class PersistenceTests {

    @Autowired ImportService importer;
    @Autowired DashboardService dashboard;
    @Autowired DonorRepository donors;

    @Test
    @Transactional
    void cleanImportSucceeds() throws ImportException {
        Donor p = donors.save(new Donor("Test", "test@example.com", ""));
        importer.importBatch("BATCH-OK", List.of(
                new ImportRow(p.getId(), 10, "TEST-A"),
                new ImportRow(p.getId(), 20, "TEST-B")));
        // no exception: the happy path works
    }

    @Test
    void dashboardProducesASummary() {
        List<String> lines = dashboard.summary();
        assertThat(lines).isNotEmpty();
    }
}
