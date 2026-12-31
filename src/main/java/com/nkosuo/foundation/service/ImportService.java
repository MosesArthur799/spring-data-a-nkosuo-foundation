package com.nkosuo.foundation.service;
import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.model.Donation;
import com.nkosuo.foundation.model.ImportAudit;
import com.nkosuo.foundation.model.Donor;
import com.nkosuo.foundation.repository.DonationRepository;
import com.nkosuo.foundation.repository.ImportAuditRepository;
import com.nkosuo.foundation.repository.DonorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class ImportService {

    private final DonorRepository donors;
    private final DonationRepository donations;
    private final ImportAuditRepository audits;

    public ImportService(DonorRepository donors, DonationRepository donations, ImportAuditRepository audits) {
        this.donors = donors;
        this.donations = donations;
        this.audits = audits;
    }

    // Import a batch of donations. We must always have an audit record of every attempt,
    // even one that fails.
    @Transactional(rollbackFor = ImportException.class)
    public void importBatch(String batchRef, List<ImportRow> rows) throws ImportException {
        audits.save(new ImportAudit(batchRef, rows.size(), "STARTED", LocalDateTime.now()));

        for (ImportRow r : rows) {
            if (donations.existsByReference(r.reference())) {
                throw new ImportException("Row " + r.reference() + " has already been imported");
            }
            Donor p = donors.findById(r.donorId())
                    .orElseThrow(() -> new IllegalArgumentException("No donor " + r.donorId()));
            Donation c = new Donation(r.amount(), r.reference(), LocalDate.now());
            p.addDonation(c);
            donations.save(c);
        }
    }
}
