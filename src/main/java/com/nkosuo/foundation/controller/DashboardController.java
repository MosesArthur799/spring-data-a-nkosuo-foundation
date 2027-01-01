package com.nkosuo.foundation.controller;

import com.nkosuo.foundation.dto.DonorTotal;
import com.nkosuo.foundation.service.DashboardService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboard;

    public DashboardController(DashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping
    public List<DonorTotal> summary() {
        return dashboard.summary();
    }
}
