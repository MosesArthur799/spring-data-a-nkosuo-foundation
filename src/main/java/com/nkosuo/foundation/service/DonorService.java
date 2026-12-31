package com.nkosuo.foundation.service;

import com.nkosuo.foundation.dto.DonorView;
import com.nkosuo.foundation.repository.DonorRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DonorService {

    private static final int PAGE_SIZE = 20;

    // Without a fixed order, a donor could appear on two pages or on none.
    private static final Sort BY_ID = Sort.by("id");

    private final DonorRepository donors;

    public DonorService(DonorRepository donors) {
        this.donors = donors;
    }

    @Transactional(readOnly = true)
    public Page<DonorView> findPage(int pageNumber) {
        return donors.findDonorViews(PageRequest.of(pageNumber, PAGE_SIZE, BY_ID));
    }
}
