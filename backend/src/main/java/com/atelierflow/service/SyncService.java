package com.atelierflow.service;

import com.atelierflow.dto.AtelierDtos.AppointmentResponse;
import com.atelierflow.dto.OperationDtos.*;
import com.atelierflow.security.TenantContext;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class SyncService {

    public record PushOperationDto(
            @NotNull UUID operationId,
            @NotBlank @Size(max = 60) String entityType,
            @NotNull UUID entityId,
            @NotBlank @Size(max = 20) String action,
            @NotNull Instant clientTimestamp,
            @NotNull JsonNode payload
    ) {}

    public record PushResultDto(
            UUID operationId,
            String status,
            String message
    ) {}

    public record PullResponseDto(
            Instant serverTimestamp,
            List<CustomerResponse> customers,
            List<ClothingModelResponse> models,
            List<OrderResponse> orders,
            List<AppointmentResponse> appointments,
            List<MeasurementProfileResponse> measurements
    ) {}

    private final CustomerService customerService;
    private final ClothingModelService modelService;
    private final OrderService orderService;
    private final CalendarService calendarService;
    private final MeasurementService measurementService;
    private final SyncOperationApplier operationApplier;

    public SyncService(
            CustomerService customerService,
            ClothingModelService modelService,
            OrderService orderService,
            CalendarService calendarService,
            MeasurementService measurementService,
            SyncOperationApplier operationApplier) {
        this.customerService = customerService;
        this.modelService = modelService;
        this.orderService = orderService;
        this.calendarService = calendarService;
        this.measurementService = measurementService;
        this.operationApplier = operationApplier;
    }

    /**
     * Chaque opération est rejouée dans sa propre transaction (voir {@link SyncOperationApplier}).
     * Une opération en échec (entité introuvable, charge invalide) est donc contenue :
     * le reste du lot est appliqué normalement et les résultats sont renvoyés op par op.
     */
    public List<PushResultDto> pushOperations(List<PushOperationDto> operations) {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID userId = TenantContext.requireUserId();
        List<PushResultDto> results = new ArrayList<>();
        for (PushOperationDto op : operations) {
            results.add(operationApplier.apply(op, workshopId, userId));
        }
        return results;
    }

    @Transactional(readOnly = true)
    public PullResponseDto pull() {
        return new PullResponseDto(
                Instant.now(),
                customerService.search(null),
                modelService.list(),
                orderService.list(null, null),
                calendarService.listAppointments(),
                measurementService.listAll()
        );
    }
}
