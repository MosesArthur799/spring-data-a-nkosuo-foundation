package com.nkosuo.foundation.service;

import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.dto.ImportRun;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.model.Donation;
import com.nkosuo.foundation.model.Donor;
import com.nkosuo.foundation.repository.DonationRepository;
import com.nkosuo.foundation.repository.DonorRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.hibernate.exception.ConstraintViolationException;
import org.hibernate.exception.ConstraintViolationException.ConstraintKind;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DonationBatchService {

    private final DonorRepository donors;
    private final DonationRepository donations;
    private final ImportAuditService audits;

    public DonationBatchService(
            DonorRepository donors, DonationRepository donations, ImportAuditService audits) {
        this.donors = donors;
        this.donations = donations;
        this.audits = audits;
    }

    // ImportException is checked, so without rollbackFor Spring would commit the earlier rows.
    // The success is recorded here so that it commits together with the money, or not at all.
    @Transactional(rollbackFor = ImportException.class)
    public void saveAll(ImportRun run, List<ImportRow> rows) throws ImportException {
        for (ImportRow row : rows) {
            save(row);
        }
        audits.recordSuccess(run);
    }

    private void save(ImportRow row) throws ImportException {
        checkReference(row);
        checkAmount(row);
        if (donations.existsByReference(row.reference())) {
            throw new ImportException(alreadyImported(row));
        }
        Donor donor = donors.findById(row.donorId())
                .orElseThrow(() -> new ImportException("Row " + row.reference()
                        + " has an unknown donor: " + row.donorId()));
        Donation donation = new Donation(row.amount(), row.reference(), LocalDate.now());
        donor.addDonation(donation);
        insert(donation, row);
    }

    // Without a reference, a repeated donation cannot be told apart from a new one.
    private void checkReference(ImportRow row) throws ImportException {
        if (row.reference() == null || row.reference().isBlank()) {
            throw new ImportException("A row for donor " + row.donorId()
                    + " with amount " + row.amount() + " has no reference");
        }
    }

    private void checkAmount(ImportRow row) throws ImportException {
        BigDecimal amount = row.amount();
        if (amount == null || amount.signum() <= 0) {
            throw new ImportException("Row " + row.reference()
                    + " must have an amount above 0, but has: " + amount);
        }
        // The database would round the extra decimals and change the money without a word.
        if (amount.stripTrailingZeros().scale() > Donation.AMOUNT_DECIMALS) {
            throw new ImportException("Row " + row.reference() + " has more than "
                    + Donation.AMOUNT_DECIMALS + " decimals: " + amount);
        }
    }

    // Another import can save the same reference just after the check above found nothing.
    private void insert(Donation donation, ImportRow row) throws ImportException {
        try {
            donations.saveAndFlush(donation);
        } catch (DataIntegrityViolationException e) {
            if (isRepeatedReference(e)) {
                throw new ImportException(alreadyImported(row), e);
            }
            throw e;
        }
    }

    // The reference is the only unique column a donation has.
    private boolean isRepeatedReference(DataIntegrityViolationException failure) {
        return failure.getCause() instanceof ConstraintViolationException violation
                && violation.getKind() == ConstraintKind.UNIQUE;
    }

    private String alreadyImported(ImportRow row) {
        return "Row " + row.reference() + " has already been imported";
    }
}
