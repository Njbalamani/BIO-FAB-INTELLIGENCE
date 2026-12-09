package com.biofab.dto.request;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TelemetryBatchRequest {
    @NotNull
    private Long bioreactorId;

    private Long fermentationRunId;

    @NotNull
    private java.util.List<TelemetryPoint> points;

    @Data
    public static class TelemetryPoint {
        @NotNull
        private com.biofab.domain.enums.ParameterType parameterType;
        @NotNull
        private Double value;
        private String unit;
        private String sensorTag;
        private java.time.Instant recordedAt;
    }
}
