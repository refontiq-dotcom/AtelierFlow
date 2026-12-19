package com.atelierflow.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "clothing_model_id")
    private ClothingModel clothingModel;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "measurement_profile_id")
    private MeasurementProfile measurementProfile;

    @Column(name = "garment_label", nullable = false, length = 150)
    private String garmentLabel;

    @Column(nullable = false)
    private int quantity = 1;

    @Column(name = "unit_price", nullable = false)
    private long unitPrice;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
    }

    public UUID getId() { return id; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public ClothingModel getClothingModel() { return clothingModel; }
    public void setClothingModel(ClothingModel clothingModel) { this.clothingModel = clothingModel; }
    public MeasurementProfile getMeasurementProfile() { return measurementProfile; }
    public void setMeasurementProfile(MeasurementProfile measurementProfile) { this.measurementProfile = measurementProfile; }
    public String getGarmentLabel() { return garmentLabel; }
    public void setGarmentLabel(String garmentLabel) { this.garmentLabel = garmentLabel; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public long getUnitPrice() { return unitPrice; }
    public void setUnitPrice(long unitPrice) { this.unitPrice = unitPrice; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
}
