package com.stockflow.controller;

import com.stockflow.dto.DashboardSummary;
import com.stockflow.dto.MonthlyPurchases;
import com.stockflow.service.DashboardService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/summary")
    public DashboardSummary getSummary() {
        return dashboardService.getSummary();
    }

    @GetMapping("/monthly-purchases")
    public List<MonthlyPurchases> getMonthlyPurchases(@RequestParam(defaultValue = "6") int months) {
        return dashboardService.getMonthlyPurchases(months);
    }
}
