package com.whaa.knowledge.dashboard.controller;

import com.whaa.knowledge.common.ApiResponse;
import com.whaa.knowledge.dashboard.service.DashboardService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin/dashboard")
public class DashboardController {
    private final DashboardService dashboardService;

    DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    ApiResponse<DashboardService.DashboardStatistics> summary() {
        return ApiResponse.ok(dashboardService.statistics());
    }
}
