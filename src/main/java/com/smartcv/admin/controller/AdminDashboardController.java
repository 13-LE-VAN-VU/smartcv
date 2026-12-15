package com.smartcv.admin.controller;

import com.smartcv.admin.dto.AdminDashboardActivityResponse;
import com.smartcv.admin.dto.AdminDashboardSummaryResponse;
import com.smartcv.admin.dto.AdminDiscoveryRunStatisticsResponse;
import com.smartcv.admin.service.AdminDashboardService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final AdminDashboardService service;

    public AdminDashboardController(AdminDashboardService service) {
        this.service = service;
    }

    @GetMapping("/summary")
    public AdminDashboardSummaryResponse summary() {
        return service.getSummary();
    }

    @GetMapping("/discovery-runs")
    public AdminDiscoveryRunStatisticsResponse discoveryRuns() {
        return service.getDiscoveryRunStatistics();
    }

    @GetMapping("/activity")
    public AdminDashboardActivityResponse activity(
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        try {
            return service.getReviewActivity(from, to);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage());
        }
    }
}
