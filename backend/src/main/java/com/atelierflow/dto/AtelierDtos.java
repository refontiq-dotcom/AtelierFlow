package com.atelierflow.dto;

import com.atelierflow.domain.MovementType;
import com.atelierflow.domain.TaskStatus;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class AtelierDtos {

    public record CreateTaskRequest(
            @NotNull UUID orderItemId,
            @NotBlank @Size(max = 150) String title,
            UUID assignedToUserId,
            LocalDate dueDate,
            String comments
    ) {}

    public record UpdateTaskRequest(
            TaskStatus status,
            UUID assignedToUserId,
            String comments
    ) {}

    public record TaskResponse(
            UUID id,
            UUID orderItemId,
            String garmentLabel,
            String orderNumber,
            String title,
            TaskStatus status,
            UUID assignedToUserId,
            String assignedToName,
            LocalDate dueDate,
            String comments
    ) {}

    public record ExpenseRequest(
            @NotBlank @Size(max = 80) String category,
            @Min(1) long amount,
            LocalDate expenseDate,
            @Size(max = 255) String description
    ) {}

    public record ExpenseResponse(
            UUID id,
            String category,
            long amount,
            LocalDate expenseDate,
            String description,
            Instant createdAt
    ) {}

    public record InventoryItemRequest(
            @NotBlank @Size(max = 150) String name,
            @NotBlank @Size(max = 60) String category,
            @Size(max = 30) String unit,
            @NotNull @DecimalMin("0") BigDecimal quantity,
            @NotNull @DecimalMin("0") BigDecimal alertThreshold
    ) {}

    public record InventoryItemResponse(
            UUID id,
            String name,
            String category,
            String unit,
            BigDecimal quantity,
            BigDecimal alertThreshold,
            boolean lowStock
    ) {}

    public record StockMovementRequest(
            @NotNull MovementType movementType,
            @NotNull @DecimalMin("0.01") BigDecimal quantity,
            UUID orderId,
            @Size(max = 255) String reason
    ) {}

    public record StockMovementResponse(
            UUID id,
            MovementType movementType,
            BigDecimal quantity,
            UUID orderId,
            String reason,
            Instant createdAt
    ) {}

    public record AppointmentRequest(
            @NotNull UUID customerId,
            UUID orderId,
            @NotBlank @Size(max = 150) String title,
            @NotNull Instant scheduledAt,
            String notes
    ) {}

    public record AppointmentResponse(
            UUID id,
            UUID customerId,
            String customerName,
            UUID orderId,
            String title,
            Instant scheduledAt,
            String notes,
            String status
    ) {}

    public record UpdateAppointmentStatusRequest(
            @NotNull @Size(max = 30) String status
    ) {}

    public record UpcomingDeliveryDto(
            UUID orderId,
            String orderNumber,
            String customerName,
            LocalDate dueDate,
            boolean overdue,
            long remainingBalance
    ) {}

    public record DashboardSummaryResponse(
            long inProgressOrders,
            long completedOrders,
            long overdueOrders,
            long totalCustomers,
            long totalPaymentsReceived,
            long totalRemainingBalances,
            long monthlyExpenses,
            long lowStockItems,
            List<UpcomingDeliveryDto> upcomingDeliveries
    ) {}
}
