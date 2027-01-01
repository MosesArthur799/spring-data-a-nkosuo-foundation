package com.nkosuo.foundation.service;

import com.nkosuo.foundation.dto.DonorView;
import com.nkosuo.foundation.repository.DonorRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SearchService {

    private final DonorRepository donors;

    public SearchService(DonorRepository donors) {
        this.donors = donors;
    }

    @Transactional(readOnly = true)
    public List<DonorView> searchByName(String text) {
        return donors.searchDonorViewsByName(text);
    }
}
