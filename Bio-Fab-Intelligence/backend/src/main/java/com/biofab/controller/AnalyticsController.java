package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.service.AiClientService;
import com.biofab.service.AnalyticsService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;
    private final AiClientService aiClientService;

    public AnalyticsController(AnalyticsService analyticsService, AiClientService aiClientService) {
        this.analyticsService = analyticsService;
        this.aiClientService = aiClientService;
    }

    @GetMapping("/overview")
    public ApiResponse<Map<String, Object>> overview() {
        return ApiResponse.ok(analyticsService.overview());
    }

    @GetMapping("/kpis")
    public ApiResponse<Map<String, Object>> kpis() {
        return ApiResponse.ok(analyticsService.kpis());
    }

    @GetMapping("/production-trend")
    public ApiResponse<Object> productionTrend(@RequestParam(defaultValue = "14") int days) {
        return ApiResponse.ok(analyticsService.productionTrend(days));
    }

    @GetMapping("/ai-health")
    public ApiResponse<Map<String, Object>> aiHealth() {
        boolean healthy = aiClientService.isHealthy();
        return ApiResponse.ok(Map.of("healthy", healthy, "service", "biofab-ai-service"));
    }

    @GetMapping("/predictions")
    public ApiResponse<Object> predictions() {
        return ApiResponse.ok(aiClientService.recentPredictions());
    }
}
