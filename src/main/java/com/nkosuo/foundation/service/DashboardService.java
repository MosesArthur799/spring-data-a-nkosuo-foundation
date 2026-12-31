package com.nkosuo.foundation.service;
import com.nkosuo.foundation.model.Donation;
import com.nkosuo.foundation.model.Donor;
import com.nkosuo.foundation.repository.DonorRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
public class DashboardService {

    private final DonorRepository donors;

    public DashboardService(DonorRepository donors) { this.donors = donors; }

    // One line per donor with the count and total of their donations.
    // The dashboard reads this on every refresh; the figures only change when an import runs.
    @Transactional(readOnly = true)
    public List<String> summary() {
        List<String> out = new ArrayList<>();
        for (Donor p : donors.findAll()) {
            double total = p.getDonations().stream().mapToDouble(Donation::getAmount).sum();
            out.add(p.getName() + ": " + p.getDonations().size() + " donations, total " + total);
        }
        return out;
    }
}
