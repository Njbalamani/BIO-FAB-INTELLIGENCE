package com.biofab.domain.entity;

import com.biofab.domain.enums.ParameterType;
import com.biofab.domain.enums.SensorStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "process_sensors", uniqueConstraints = @UniqueConstraint(columnNames = "sensor_tag"))
public class ProcessSensor extends BaseEntity {

    @Column(name = "sensor_tag", nullable = false, length = 64)
    private String sensorTag;

    @Column(nullable = false, length = 128)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bioreactor_id", nullable = false)
    private Bioreactor bioreactor;

    @Enumerated(EnumType.STRING)
    @Column(name = "parameter_type", nullable = false, length = 32)
    private ParameterType parameterType;

    @Column(length = 32)
    private String unit;

    @Column(name = "min_value")
    private Double minValue;

    @Column(name = "max_value")
    private Double maxValue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private SensorStatus status = SensorStatus.ACTIVE;

    @Column(name = "mqtt_topic", length = 128)
    private String mqttTopic;
}
