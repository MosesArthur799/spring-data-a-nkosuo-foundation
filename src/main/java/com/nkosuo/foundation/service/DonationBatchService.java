package com.nkosuo.foundation.service;

import com.nkosuo.foundation.dto.ImportRow;
import com.nkosuo.foundation.exception.ImportException;
import com.nkosuo.foundation.model.Donation;
import com.nkosuo.foundation.model.Donor;
import com.nkosuo.foundation.repository.DonationRepository;
import com.nkosuo.foundation.repository.DonorRepository;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DonationBatchService {

    private final DonorRepository donors;
    private final DonationRepository donations;

    public DonationBatchService(DonorRepository donors, DonationRepository donations) {
        this.donors = donors;
        this.donations = donations;
    }

    // ImportException is checked, so without rollbackFor Spring would commit the earlier rows.
    @Transactional(rollbackFor = ImportException.class)
    public void saveAll(List<ImportRow> rows) throws ImportException {
        for (ImportRow row : rows) {
            save(row);
        }
    }

    private void save(ImportRow row) throws ImportException {
        if (donations.existsByReference(row.reference())) {
            throw new ImportException("Row " + row.reference() + " has already been imported");
        }
        Donor donor = donors.findById(row.donorId())
                .orElseThrow(() -> new ImportException("Row " + row.reference()
                        + " has an unknown donor: " + row.donorId()));
        Donation donation = new Donation(row.amount(), row.reference(), LocalDate.now());
        donor.addDonation(donation);
        donations.save(donation);
    }
}
