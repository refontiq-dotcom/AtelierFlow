package com.atelierflow.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.UUID;

@Entity
@Table(name = "measurements")
public class Measurement {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "profile_id", nullable = false)
    private MeasurementProfile profile;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "value_cm", nullable = false, precision = 7, scale = 2)
    private BigDecimal valueCm;

    @Column(nullable = false, length = 16)
    private String unit = "cm";

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (unit == null || unit.isBlank()) unit = "cm";
    }

    public UUID getId() { return id; }
    public MeasurementProfile getProfile() { return profile; }
    public void setProfile(MeasurementProfile profile) { this.profile = profile; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getValueCm() { return valueCm; }
    public void setValueCm(BigDecimal valueCm) { this.valueCm = valueCm; }
    public String getUnit() { return unit; }
    public void setUnit(String unit) { this.unit = unit; }
    public int getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(int displayOrder) { this.displayOrder = displayOrder; }
}
