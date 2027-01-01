package com.nkosuo.foundation;

import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nkosuo.foundation.model.Donation;
import com.nkosuo.foundation.repository.DonationRepository;
import com.nkosuo.foundation.repository.DonorRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.annotation.Transactional;

// Skips the import's own check on purpose, because two imports can both pass it at once.
// Transactional, so a repeated donation never stays in the shared test database.
@SpringBootTest
@Transactional
class DonationReferenceTest {

    private static final long DONOR_ID = 1L;
    private static final String ALREADY_IMPORTED_REFERENCE = "REF-1-2";

    @Autowired
    private DonationRepository donations;

    @Autowired
    private DonorRepository donors;

    @Test
    void databaseRefusesARepeatedReference() {
        Donation repeated = new Donation(
                BigDecimal.valueOf(200), ALREADY_IMPORTED_REFERENCE, LocalDate.now());
        repeated.setDonor(donors.getReferenceById(DONOR_ID));

        assertThatThrownBy(() -> donations.saveAndFlush(repeated))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("Unique index");
    }
}
