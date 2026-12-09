package com.biofab.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "node_metrics", indexes = {
        @Index(name = "idx_node_metric_node_time", columnList = "node_id, recorded_at"),
        @Index(name = "idx_node_metric_time", columnList = "recorded_at")
})
public class NodeMetric extends BaseEntity {

    @Column(name = "node_id", nullable = false, length = 128)
    private String nodeId;

    @Column(length = 128)
    private String hostname;

    @Column(name = "os_name", length = 128)
    private String osName;

    @Column(name = "kernel_version", length = 128)
    private String kernelVersion;

    @Column(name = "cpu_percent")
    private Double cpuPercent;

    @Column(name = "memory_percent")
    private Double memoryPercent;

    @Column(name = "disk_percent")
    private Double diskPercent;

    @Column(name = "load_avg_1")
    private Double loadAvg1;

    @Column(name = "load_avg_5")
    private Double loadAvg5;

    @Column(name = "uptime_seconds")
    private Double uptimeSeconds;

    @Column(name = "process_count")
    private Integer processCount;

    @Column(name = "network_rx_bytes")
    private Double networkRxBytes;

    @Column(name = "network_tx_bytes")
    private Double networkTxBytes;

    @Column(name = "agent_version", length = 32)
    private String agentVersion;

    @Column(name = "recorded_at", nullable = false)
    private Instant recordedAt = Instant.now();
}
