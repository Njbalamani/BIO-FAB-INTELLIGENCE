package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.service.AiClientService;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Proxies AI requests from the frontend through the authenticated Java backend
 * to the internal FastAPI service. Keeps the AI service off the public network.
 */
@RestController
@RequestMapping("/api/v1/ai")
public class AiController {

    private final AiClientService aiClientService;

    public AiController(AiClientService aiClientService) {
        this.aiClientService = aiClientService;
    }

    @PostMapping("/bioprocess/analyze")
    public ApiResponse<Map<String, Object>> analyze(@RequestBody Map<String, Object> payload) {
        return ApiResponse.ok(aiClientService.post("/ai/v1/bioprocess/analyze", payload));
    }

    @PostMapping("/fermentation/predict")
    public ApiResponse<Map<String, Object>> predictFermentation(@RequestBody Map<String, Object> payload) {
        return ApiResponse.ok(aiClientService.post("/ai/v1/fermentation/predict", payload));
    }

    @PostMapping("/yield/estimate")
    public ApiResponse<Map<String, Object>> estimateYield(@RequestBody Map<String, Object> payload) {
        Long batchId = payload.get("batch_id") != null ? ((Number) payload.get("batch_id")).longValue() : null;
        Double horizon = payload.get("horizon_hours") != null
                ? ((Number) payload.get("horizon_hours")).doubleValue() : 24.0;
        if (batchId == null) {
            return ApiResponse.ok(aiClientService.post("/ai/v1/yield/estimate", payload));
        }
        return ApiResponse.ok(aiClientService.estimateYield(batchId, horizon));
    }

    @PostMapping("/deviations/detect")
    public ApiResponse<Map<String, Object>> detectDeviations(@RequestBody Map<String, Object> payload) {
        return ApiResponse.ok(aiClientService.post("/ai/v1/deviations/detect", payload));
    }

    @PostMapping("/equipment/predict")
    public ApiResponse<Map<String, Object>> predictEquipment(@RequestBody Map<String, Object> payload) {
        return ApiResponse.ok(aiClientService.post("/ai/v1/equipment/predict", payload));
    }

    @PostMapping("/quality/analyze")
    public ApiResponse<Map<String, Object>> analyzeQuality(@RequestBody Map<String, Object> payload) {
        return ApiResponse.ok(aiClientService.post("/ai/v1/quality/analyze", payload));
    }
}
