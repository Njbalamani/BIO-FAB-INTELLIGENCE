package com.biofab.dto.request;

import com.biofab.domain.enums.ParameterType;
import com.biofab.domain.enums.SensorStatus;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class SensorRequest {
    private String sensorTag;
    private String name;

    @NotNull
    private Long bioreactorId;

    @NotNull
    private ParameterType parameterType;

    private String unit;
    private Double minValue;
    private Double maxValue;
    private SensorStatus status;
    private String mqttTopic;
}
