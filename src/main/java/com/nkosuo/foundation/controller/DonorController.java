package com.nkosuo.foundation.controller;

import com.nkosuo.foundation.dto.DonorView;
import com.nkosuo.foundation.service.DonorService;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/donors")
public class DonorController {

    private final DonorService donors;

    public DonorController(DonorService donors) {
        this.donors = donors;
    }

    @GetMapping
    public PagedModel<DonorView> list(
            @RequestParam(defaultValue = "0") @PositiveOrZero int page) {
        return new PagedModel<>(donors.findPage(page));
    }
}
