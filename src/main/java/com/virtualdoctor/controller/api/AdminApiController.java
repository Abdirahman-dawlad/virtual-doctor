package com.virtualdoctor.controller.api;

import com.virtualdoctor.dto.AdminStats;
import com.virtualdoctor.service.AdminStatsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin")
public class AdminApiController {

    private final AdminStatsService statsService;

    public AdminApiController(AdminStatsService statsService) { this.statsService = statsService; }

    @GetMapping("/stats")
    public AdminStats stats() { return statsService.stats(); }
}
