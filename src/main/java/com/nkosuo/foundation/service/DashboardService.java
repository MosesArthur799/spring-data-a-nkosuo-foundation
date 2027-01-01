package com.nkosuo.foundation.service;

import static com.nkosuo.foundation.config.CacheConfig.DASHBOARD_CACHE;

import com.nkosuo.foundation.dto.DonorTotal;
import com.nkosuo.foundation.repository.DonorRepository;
import java.util.List;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DashboardService {

    private final DonorRepository donors;

    public DashboardService(DonorRepository donors) {
        this.donors = donors;
    }

    // Lines of text, because the team's test and the dashboard page already rely on them.
    @Cacheable(DASHBOARD_CACHE)
    @Transactional(readOnly = true)
    public List<String> summary() {
        return donors.findDonorTotals().stream()
                .map(this::formatDonorTotal)
                .toList();
    }

    private String formatDonorTotal(DonorTotal donor) {
        return donor.donorName() + ": " + donor.donationCount()
                + " donations, total " + donor.totalAmount();
    }
}
