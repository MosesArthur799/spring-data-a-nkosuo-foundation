package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.service.ImportService;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

// Its own database, so the imported donations do not change what other tests count.
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:import-history;DB_CLOSE_DELAY=-1",
    "imports.run-by=Ama Mensah"
})
class ImportHistoryTest {

    private static final String IMPORTS_URL = "/api/imports";
    private static final long DONOR_ID = 1L;
    private static final long UNKNOWN_DONOR_ID = 9999L;
    private static final String ALREADY_IMPORTED_REFERENCE = "REF-1-2";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private ImportService importer;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context).build();
    }

    @Test
    void historyShowsTheNewestImportFirst() throws Exception {
        importOneRow("HISTORY-OLDER", "HISTORY-1");
        importOneRow("HISTORY-NEWER", "HISTORY-2");

        mockMvc.perform(get(IMPORTS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].batchRef").value("HISTORY-NEWER"))
                .andExpect(jsonPath("$.content[1].batchRef").value("HISTORY-OLDER"));
    }

    @Test
    void historyShowsAFailedImport() throws Exception {
        assertThatThrownBy(() -> importOneRow("HISTORY-BAD", ALREADY_IMPORTED_REFERENCE))
                .isInstanceOf(ImportException.class);

        mockMvc.perform(get(IMPORTS_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].batchRef").value("HISTORY-BAD"))
                .andExpect(jsonPath("$.content[0].status").value("FAILED"));
    }

    @Test
    void repeatedDonationIsGivenAsTheReason() throws Exception {
        assertThatThrownBy(() -> importOneRow("HISTORY-REPEAT", ALREADY_IMPORTED_REFERENCE))
                .isInstanceOf(ImportException.class);

        expectNewestFailureReason("Row REF-1-2 has already been imported");
    }

    @Test
    void unknownDonorIsGivenAsTheReason() throws Exception {
        List<ImportRow> rows = List.of(new ImportRow(UNKNOWN_DONOR_ID, 50, "HISTORY-3"));

        assertThatThrownBy(() -> importer.importBatch("HISTORY-NO-DONOR", rows))
                .isInstanceOf(ImportException.class);

        expectNewestFailureReason("Row HISTORY-3 has an unknown donor: 9999");
    }

    @Test
    void historyShowsWhoRanTheImport() throws Exception {
        importOneRow("HISTORY-WHO", "HISTORY-5");

        mockMvc.perform(get(IMPORTS_URL))
                .andExpect(jsonPath("$.content[0].importedBy").value("Ama Mensah"));
    }

    // The technical message could show database details, so staff get a plain sentence.
    @Test
    void unexpectedErrorIsGivenAsAPlainReason() throws Exception {
        List<ImportRow> rows = List.of(new ImportRow(null, 50, "HISTORY-4"));

        assertThatThrownBy(() -> importer.importBatch("HISTORY-UNEXPECTED", rows))
                .isInstanceOf(RuntimeException.class);

        expectNewestFailureReason("Unexpected error. Ask support to check the application log.");
    }

    private void expectNewestFailureReason(String reason) throws Exception {
        mockMvc.perform(get(IMPORTS_URL))
                .andExpect(jsonPath("$.content[0].failureReason").value(reason));
    }

    private void importOneRow(String batchRef, String reference) throws ImportException {
        importer.importBatch(batchRef, List.of(new ImportRow(DONOR_ID, 50, reference)));
    }
}
