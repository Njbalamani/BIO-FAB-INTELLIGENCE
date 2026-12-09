package com.biofab.service;

import com.biofab.domain.entity.YieldPrediction;
import com.biofab.domain.entity.FermentationRun;
import com.biofab.domain.entity.ProductionBatch;
import com.biofab.repository.FermentationRunRepository;
import com.biofab.repository.ProductionBatchRepository;
import com.biofab.repository.YieldPredictionRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.time.Instant;
import java.util.List;
import java.util.Map;

/**
 * Client that proxies requests to the Python FastAPI AI microservice and
 * persists relevant results (e.g. yield predictions) back into the database.
 * Where the AI service is unreachable, it returns a clearly-labelled
 * service-unavailable response rather than fabricating predictions.
 */
@Service
public class AiClientService {

    private final RestClient restClient;
    private final YieldPredictionRepository yieldPredictionRepository;
    private final ProductionBatchRepository batchRepository;
    private final FermentationRunRepository runRepository;

    public AiClientService(@Value("${biofab.ai.base-url}") String baseUrl,
                           YieldPredictionRepository yieldPredictionRepository,
                           ProductionBatchRepository batchRepository,
                           FermentationRunRepository runRepository) {
        this.restClient = RestClient.builder().baseUrl(baseUrl).build();
        this.yieldPredictionRepository = yieldPredictionRepository;
        this.batchRepository = batchRepository;
        this.runRepository = runRepository;
    }

    public boolean isHealthy() {
        try {
            Map<?, ?> res = restClient.get().uri("/ai/v1/health")
                    .accept(MediaType.APPLICATION_JSON).retrieve().body(Map.class);
            return res != null && "ok".equalsIgnoreCase(String.valueOf(res.get("status")));
        } catch (Exception e) {
            return false;
        }
    }

    public Map<String, Object> estimateYield(Long batchId, Double horizonHours) {
        ProductionBatch batch = batchRepository.findById(batchId)
                .orElseThrow(() -> new com.biofab.common.exception.ResourceNotFoundException("Batch not found: " + batchId));
        Map<String, Object> payload = new java.util.HashMap<>();
        payload.put("batch_id", batchId);
        payload.put("fermentation_run_id", batch.getFermentationRun() != null ? batch.getFermentationRun().getId() : null);
        payload.put("horizon_hours", horizonHours != null ? horizonHours : 24.0);
        if (batch.getFermentationRun() != null) {
            FermentationRun run = batch.getFermentationRun();
            payload.put("organism", run.getOrganism());
            payload.put("initial_volume_liters", run.getInitialVolumeLiters());
            payload.put("planned_duration_hours", run.getPlannedDurationHours());
        }
        payload.put("planned_quantity", batch.getPlannedQuantity());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> res = restClient.post().uri("/ai/v1/yield/estimate")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(Map.class);
            persistPrediction(batch, res);
            return res;
        } catch (Exception e) {
            return Map.of(
                    "status", "unavailable",
                    "message", "AI service is not reachable: " + e.getMessage(),
                    "batch_id", batchId
            );
        }
    }

    @SuppressWarnings("unchecked")
    private void persistPrediction(ProductionBatch batch, Map<String, Object> res) {
        if (res == null) return;
        Object pred = res.get("predicted_yield");
        if (pred == null) pred = res.get("predicted_yield_percent");
        if (pred == null) return;
        YieldPrediction yp = new YieldPrediction();
        yp.setProductionBatch(batch);
        yp.setFermentationRun(batch.getFermentationRun());
        yp.setPredictedYield(((Number) pred).doubleValue());
        Object pct = res.get("predicted_yield_percent");
        if (pct instanceof Number n) yp.setPredictedYieldPercent(n.doubleValue());
        Object lo = res.get("confidence_lower");
        if (lo instanceof Number n) yp.setConfidenceLower(n.doubleValue());
        Object hi = res.get("confidence_upper");
        if (hi instanceof Number n) yp.setConfidenceUpper(n.doubleValue());
        yp.setModelName(String.valueOf(res.getOrDefault("model_name", "xgboost-yield")));
        yp.setModelVersion(String.valueOf(res.getOrDefault("model_version", "v1")));
        yp.setExplanationJson(toJson(res.get("explanation")));
        yp.setPredictedAt(Instant.now());
        if (res.get("horizon_hours") instanceof Number n) yp.setHorizonHours(n.doubleValue());
        yieldPredictionRepository.save(yp);
    }

    public Map<String, Object> post(String path, Map<String, Object> payload) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> res = restClient.post().uri(path)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(payload)
                    .retrieve()
                    .body(Map.class);
            return res;
        } catch (Exception e) {
            return Map.of("status", "unavailable", "message", "AI service is not reachable: " + e.getMessage());
        }
    }

    private String toJson(Object o) {
        if (o == null) return null;
        try {
            return new com.fasterxml.jackson.databind.ObjectMapper().writeValueAsString(o);
        } catch (Exception e) {
            return String.valueOf(o);
        }
    }

    public List<YieldPrediction> recentPredictions() {
        return yieldPredictionRepository.findTop20ByOrderByPredictedAtDesc();
    }
}
