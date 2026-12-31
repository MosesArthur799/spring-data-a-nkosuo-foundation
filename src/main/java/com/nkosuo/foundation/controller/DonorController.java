package com.nkosuo.foundation.controller;
import com.nkosuo.foundation.dto.DonorView;
import com.nkosuo.foundation.repository.DonorRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/donors")
public class DonorController {

    private final DonorRepository donors;

    public DonorController(DonorRepository donors) { this.donors = donors; }

    // Lists every donor, all at once.
    @GetMapping
    public List<DonorView> list() {
        return donors.findAll().stream()
                .map(p -> new DonorView(p.getId(), p.getName(), p.getDonations().size()))
                .toList();
    }
}
