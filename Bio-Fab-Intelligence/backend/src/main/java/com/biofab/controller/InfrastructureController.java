package com.biofab.controller;

import com.biofab.common.ApiResponse;
import com.biofab.domain.entity.NodeMetric;
import com.biofab.repository.NodeMetricRepository;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.lang.management.ManagementFactory;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Infrastructure monitoring. Exposes real JVM/host metrics for the backend node
 * and ingests metrics posted by Linux edge agents (authenticated by an agent key).
 */
@RestController
@RequestMapping("/api/v1/infrastructure")
public class InfrastructureController {

    private final NodeMetricRepository nodeMetricRepository;

    @Value("${biofab.monitor.agent-key:change-me-agent-key}")
    private String agentKey;

    public InfrastructureController(NodeMetricRepository nodeMetricRepository) {
        this.nodeMetricRepository = nodeMetricRepository;
    }

    @GetMapping("/system")
    public ApiResponse<Map<String, Object>> system() {
        Map<String, Object> m = new LinkedHashMap<>();
        Runtime rt = Runtime.getRuntime();
        java.lang.management.OperatingSystemMXBean os =
                ManagementFactory.getOperatingSystemMXBean();
        m.put("osName", os.getName());
        m.put("osVersion", os.getVersion());
        m.put("availableProcessors", os.getAvailableProcessors());
        m.put("systemLoadAverage", os.getSystemLoadAverage());
        m.put("jvmUptimeSeconds", ManagementFactory.getRuntimeMXBean().getUptime() / 1000.0);
        long heapUsed = rt.totalMemory() - rt.freeMemory();
        m.put("heapUsedMb", Math.round(heapUsed / (1024.0 * 1024.0) * 10) / 10.0);
        m.put("heapMaxMb", Math.round(rt.maxMemory() / (1024.0 * 1024.0) * 10) / 10.0);

        if (os instanceof com.sun.management.OperatingSystemMXBean sun) {
            m.put("processCpuLoad", round(sun.getProcessCpuLoad() * 100));
            try {
                m.put("systemCpuLoad", round(sun.getCpuLoad() * 100));
            } catch (Throwable ignored) {
                // getCpuLoad may be unavailable on some platforms
            }
            m.put("physicalTotalMb", Math.round(sun.getTotalMemorySize() / (1024.0 * 1024.0) * 10) / 10.0);
            m.put("physicalFreeMb", Math.round(sun.getFreeMemorySize() / (1024.0 * 1024.0) * 10) / 10.0);
        }
        java.io.File root = new java.io.File("/");
        if (!root.exists()) root = new java.io.File("C:\\");
        m.put("diskTotalGb", Math.round(root.getTotalSpace() / (1024.0 * 1024.0 * 1024.0) * 10) / 10.0);
        m.put("diskFreeGb", Math.round(root.getUsableSpace() / (1024.0 * 1024.0 * 1024.0) * 10) / 10.0);
        m.put("timestamp", Instant.now().toString());
        return ApiResponse.ok(m);
    }

    @PostMapping("/ingest")
    public ApiResponse<Map<String, Object>> ingest(@RequestHeader(value = "X-Agent-Key", required = false) String key,
                                                   @RequestBody NodeMetricPayload payload) {
        if (key == null || !key.equals(agentKey)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid agent key");
        }
        NodeMetric n = new NodeMetric();
        n.setNodeId(payload.getNodeId());
        n.setHostname(payload.getHostname());
        n.setOsName(payload.getOsName());
        n.setKernelVersion(payload.getKernelVersion());
        n.setCpuPercent(payload.getCpuPercent());
        n.setMemoryPercent(payload.getMemoryPercent());
        n.setDiskPercent(payload.getDiskPercent());
        n.setLoadAvg1(payload.getLoadAvg1());
        n.setLoadAvg5(payload.getLoadAvg5());
        n.setUptimeSeconds(payload.getUptimeSeconds());
        n.setProcessCount(payload.getProcessCount());
        n.setNetworkRxBytes(payload.getNetworkRxBytes());
        n.setNetworkTxBytes(payload.getNetworkTxBytes());
        n.setAgentVersion(payload.getAgentVersion());
        n.setRecordedAt(payload.getRecordedAt() != null ? payload.getRecordedAt() : Instant.now());
        nodeMetricRepository.save(n);
        return ApiResponse.ok(Map.of("ingested", true, "nodeId", n.getNodeId()));
    }

    @GetMapping("/nodes")
    public ApiResponse<List<NodeMetric>> nodes() {
        // Latest record per node.
        List<NodeMetric> all = nodeMetricRepository.findTop500ByOrderByRecordedAtDesc();
        Map<String, NodeMetric> latest = new LinkedHashMap<>();
        for (NodeMetric n : all) {
            latest.putIfAbsent(n.getNodeId(), n);
        }
        return ApiResponse.ok(new ArrayList<>(latest.values()));
    }

    @GetMapping("/nodes/{nodeId}/history")
    public ApiResponse<List<NodeMetric>> history(@PathVariable String nodeId) {
        return ApiResponse.ok(nodeMetricRepository.findByNodeIdOrderByRecordedAtDesc(nodeId));
    }

    private double round(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) return 0.0;
        return Math.round(v * 100.0) / 100.0;
    }

    @Data
    public static class NodeMetricPayload {
        @NotBlank
        private String nodeId;
        private String hostname;
        private String osName;
        private String kernelVersion;
        private Double cpuPercent;
        private Double memoryPercent;
        private Double diskPercent;
        private Double loadAvg1;
        private Double loadAvg5;
        private Double uptimeSeconds;
        private Integer processCount;
        private Double networkRxBytes;
        private Double networkTxBytes;
        private String agentVersion;
        private Instant recordedAt;
    }
}
