package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.doReturn;

import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.dto.ImportRun;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.model.Donation;
import com.nkosuo.foundation.model.ImportAudit;
import com.nkosuo.foundation.repository.DonationRepository;
import com.nkosuo.foundation.repository.ImportAuditRepository;
import com.nkosuo.foundation.service.DonationBatchService;
import com.nkosuo.foundation.service.ImportService;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

// Its own database, so the imported donations do not change what other tests count.
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:import-rules;DB_CLOSE_DELAY=-1",
    "imports.run-by=Ama Mensah"
})
class ImportRulesTest {

    private static final long DONOR_ID = 1L;
    private static final long MISSING_AUDIT_ID = 9999L;
    private static final String ALREADY_IMPORTED_REFERENCE = "REF-1-2";

    @Autowired
    private ImportService importer;

    @Autowired
    private ImportAuditRepository audits;

    @Autowired
    private DonationBatchService donationBatches;

    @MockitoSpyBean
    private DonationRepository donations;

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-500", "0", "10.005"})
    void badAmountIsRejectedAndNothingIsSaved(BigDecimal amount) {
        long donationsBefore = donations.count();

        assertThatThrownBy(() -> importRow("RULES-AMOUNT", amount, "RULES-1"))
                .isInstanceOf(ImportException.class)
                .hasMessageContaining("RULES-1");

        assertThat(donations.count()).isEqualTo(donationsBefore);
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = "  ")
    void rowWithNoReferenceIsRejectedAndNothingIsSaved(String reference) {
        long donationsBefore = donations.count();

        assertThatThrownBy(() -> importRow("RULES-NO-REFERENCE", BigDecimal.TEN, reference))
                .isInstanceOf(ImportException.class)
                .hasMessage("A row for donor 1 with amount 10 has no reference");

        assertThat(donations.count()).isEqualTo(donationsBefore);
    }

    @Test
    void cleanImportSavesEveryRow() throws ImportException {
        long donationsBefore = donations.count();

        importer.importBatch("RULES-CLEAN", List.of(
                new ImportRow(DONOR_ID, 10, "RULES-5"),
                new ImportRow(DONOR_ID, 20, "RULES-6")));

        assertThat(donations.count()).isEqualTo(donationsBefore + 2);
    }

    @Test
    void centsAreKeptExactly() throws ImportException {
        importRow("RULES-CENTS", new BigDecimal("10.10"), "RULES-2");

        assertThat(findDonation("RULES-2").getAmount()).isEqualByComparingTo("10.10");
    }

    @Test
    void donationSaysWhoRecordedIt() throws ImportException {
        importRow("RULES-WHO", BigDecimal.TEN, "RULES-3");

        assertThat(findDonation("RULES-3").getRecordedBy()).isEqualTo("Ama Mensah");
    }

    // The check is made to find nothing, as it does when two imports run at the same moment.
    @Test
    void importThatLosesARaceGetsTheClearReason() {
        doReturn(false).when(donations).existsByReference(ALREADY_IMPORTED_REFERENCE);

        assertThatThrownBy(() ->
                importRow("RULES-RACE", BigDecimal.TEN, ALREADY_IMPORTED_REFERENCE))
                .isInstanceOf(ImportException.class)
                .hasMessage("Row REF-1-2 has already been imported");

        assertThat(statusOf("RULES-RACE")).isEqualTo("FAILED");
    }

    @Test
    void donationsAreNotKeptWhenTheSuccessCannotBeRecorded() {
        List<ImportRow> rows = List.of(new ImportRow(DONOR_ID, 10, "RULES-4"));
        ImportRun runWithNoAudit = new ImportRun(MISSING_AUDIT_ID, "RULES-NO-AUDIT");
        long donationsBefore = donations.count();

        assertThatThrownBy(() -> donationBatches.saveAll(runWithNoAudit, rows))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("RULES-NO-AUDIT");

        assertThat(donations.count()).isEqualTo(donationsBefore);
    }

    private void importRow(String batchRef, BigDecimal amount, String reference)
            throws ImportException {
        importer.importBatch(batchRef, List.of(new ImportRow(DONOR_ID, amount, reference)));
    }

    private Donation findDonation(String reference) {
        return donations.findAll().stream()
                .filter(donation -> reference.equals(donation.getReference()))
                .findFirst()
                .orElseThrow();
    }

    private String statusOf(String batchRef) {
        return audits.findAll().stream()
                .filter(audit -> batchRef.equals(audit.getBatchRef()))
                .map(ImportAudit::getStatus)
                .findFirst()
                .orElseThrow();
    }
}
