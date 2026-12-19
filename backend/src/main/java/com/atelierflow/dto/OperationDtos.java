package com.atelierflow.dto;

import com.atelierflow.domain.OrderStatus;
import com.atelierflow.domain.PaymentMethod;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class OperationDtos {

    public record CustomerRequest(
            UUID id,
            @NotBlank @Size(max = 150) String fullName,
            @NotBlank @Size(max = 40) String phone,
            @Size(max = 255) String neighborhoodAddress,
            String notes,
            @Size(max = 500) String photoUrl
    ) {}

    public record CustomerResponse(
            UUID id,
            String fullName,
            String phone,
            String neighborhoodAddress,
            String notes,
            String photoUrl,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record MeasurementItemDto(
            @NotBlank @Size(max = 100) String name,
            @NotNull BigDecimal valueCm,
            @Size(max = 16) String unit
    ) {}

    public record MeasurementProfileRequest(
            UUID id,
            @NotBlank @Size(max = 80) String garmentType,
            @NotBlank @Size(max = 150) String label,
            LocalDate takenAt,
            String comments,
            @Size(max = 500) String photoUrl,
            @Valid @NotNull List<MeasurementItemDto> measurements
    ) {}

    public record MeasurementProfileResponse(
            UUID id,
            UUID customerId,
            String garmentType,
            String label,
            LocalDate takenAt,
            String comments,
            String photoUrl,
            List<MeasurementItemDto> measurements,
            Instant createdAt
    ) {}

    public record ClothingModelRequest(
            UUID id,
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 80) String category,
            String description,
            @Size(max = 120) String fabricType,
            String makingInstructions,
            Long indicativePrice,
            Integer estimatedHours,
            @Size(max = 500) String photoUrl
    ) {}

    public record ClothingModelResponse(
            UUID id,
            String name,
            String category,
            String description,
            String fabricType,
            String makingInstructions,
            Long indicativePrice,
            Integer estimatedHours,
            String photoUrl,
            Instant createdAt
    ) {}

    public record OrderItemRequest(
            UUID clothingModelId,
            UUID measurementProfileId,
            @NotBlank @Size(max = 150) String garmentLabel,
            @Min(1) int quantity,
            @Min(0) long unitPrice,
            String notes
    ) {}

    public record OrderItemResponse(
            UUID id,
            UUID clothingModelId,
            UUID measurementProfileId,
            String garmentLabel,
            int quantity,
            long unitPrice,
            String notes
    ) {}

    public record CreateOrderRequest(
            UUID id,
            @NotNull UUID customerId,
            @Min(0) long agreedPrice,
            @Min(0) Long initialDeposit,
            PaymentMethod depositMethod,
            LocalDate dueDate,
            String specialInstructions,
            UUID assignedToUserId,
            @Size(max = 500) String referencePhotoUrl,
            @Valid List<OrderItemRequest> items
    ) {}

    public record UpdateOrderStatusRequest(
            @NotNull OrderStatus status
    ) {}

    public record OrderResponse(
            UUID id,
            String orderNumber,
            UUID customerId,
            String customerName,
            String customerPhone,
            OrderStatus status,
            long agreedPrice,
            long totalPaid,
            long remainingBalance,
            LocalDate dueDate,
            String specialInstructions,
            UUID assignedToUserId,
            String assignedToName,
            String referencePhotoUrl,
            List<OrderItemResponse> items,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record PaymentRequest(
            UUID id,
            @Min(1) long amount,
            @NotNull PaymentMethod paymentMethod,
            @Size(max = 80) String customMethodLabel,
            String notes
    ) {}

    public record PaymentResponse(
            UUID id,
            UUID orderId,
            long amount,
            PaymentMethod paymentMethod,
            String customMethodLabel,
            Instant paidAt,
            String notes
    ) {}
}
