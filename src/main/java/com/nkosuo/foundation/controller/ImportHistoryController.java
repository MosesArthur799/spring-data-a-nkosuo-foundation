package com.nkosuo.foundation.controller;

import com.nkosuo.foundation.dto.ImportView;
import com.nkosuo.foundation.service.ImportHistoryService;
import jakarta.validation.constraints.PositiveOrZero;
import org.springframework.data.web.PagedModel;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/imports")
public class ImportHistoryController {

    private final ImportHistoryService history;

    public ImportHistoryController(ImportHistoryService history) {
        this.history = history;
    }

    @GetMapping
    public PagedModel<ImportView> list(
            @RequestParam(defaultValue = "0") @PositiveOrZero int page) {
        return new PagedModel<>(history.findPage(page));
    }
}
