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

    @Cacheable(DASHBOARD_CACHE)
    @Transactional(readOnly = true)
    public List<DonorTotal> summary() {
        return donors.findDonorTotals();
    }
}
