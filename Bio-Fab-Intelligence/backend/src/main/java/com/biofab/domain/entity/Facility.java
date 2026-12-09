package com.biofab.domain.entity;

import com.biofab.domain.enums.FacilityStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "facilities", uniqueConstraints = @UniqueConstraint(columnNames = "code"))
public class Facility extends BaseEntity {

    @Column(nullable = false, length = 64)
    private String code;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(length = 255)
    private String location;

    @Column(length = 64)
    private String country;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private FacilityStatus status = FacilityStatus.ACTIVE;

    @Column(name = "production_capacity_liters")
    private Double productionCapacityLiters;

    @Column(name = "contact_email", length = 128)
    private String contactEmail;

    @Column(length = 1000)
    private String description;
}
