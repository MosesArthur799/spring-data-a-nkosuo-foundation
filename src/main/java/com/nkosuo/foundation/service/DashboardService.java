package com.nkosuo.foundation.service;

import com.nkosuo.foundation.dto.DonorTotal;
import com.nkosuo.foundation.repository.DonorRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final DonorRepository donors;

    public DashboardService(DonorRepository donors) {
        this.donors = donors;
    }

    @Transactional(readOnly = true)
    public List<String> summary() {
        return donors.findDonorTotals().stream()
                .map(this::describe)
                .toList();
    }

    private String describe(DonorTotal donor) {
        return donor.donorName() + ": " + donor.donationCount()
                + " donations, total " + donor.totalAmount();
    }
}
