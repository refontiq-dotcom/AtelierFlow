package com.atelierflow.service;

import com.atelierflow.domain.SyncOperation;
import com.atelierflow.dto.AtelierDtos.AppointmentRequest;
import com.atelierflow.dto.AtelierDtos.UpdateAppointmentStatusRequest;
import com.atelierflow.dto.OperationDtos.*;
import com.atelierflow.repository.SyncOperationRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

/**
 * Rejoue une opération de synchronisation à la fois dans sa propre transaction
 * (REQUIRES_NEW). Ainsi, une opération qui échoue (entité introuvable, charge
 * invalide) ne contamine plus le reste du lot : seule la transaction dédiée est
 * annulée, et la boucle extérieure note simplement « ERROR » pour cette
 * opération. Sans ce mécanisme, l'exception interne marquait la transaction
 * partagée du lot comme rollback-only et le commit final lèvait une
 * UnexpectedRollbackException, perdant y compris les opérations valides.
 */
@Service
public class SyncOperationApplier {

    private static final Logger log = LoggerFactory.getLogger(SyncOperationApplier.class);
    private static final int MAX_OPERATION_PAYLOAD_BYTES = 64 * 1024;

    private final SyncOperationRepository syncRepository;
    private final CustomerService customerService;
    private final ClothingModelService modelService;
    private final OrderService orderService;
    private final PaymentService paymentService;
    private final CalendarService calendarService;
    private final MeasurementService measurementService;
    private final ObjectMapper objectMapper;
    private final TransactionTemplate requiresNew;

    public SyncOperationApplier(
            SyncOperationRepository syncRepository,
            CustomerService customerService,
            ClothingModelService modelService,
            OrderService orderService,
            PaymentService paymentService,
            CalendarService calendarService,
            MeasurementService measurementService,
            ObjectMapper objectMapper,
            PlatformTransactionManager transactionManager) {
        this.syncRepository = syncRepository;
        this.customerService = customerService;
        this.modelService = modelService;
        this.orderService = orderService;
        this.paymentService = paymentService;
        this.calendarService = calendarService;
        this.measurementService = measurementService;
        this.objectMapper = objectMapper;
        this.requiresNew = new TransactionTemplate(transactionManager);
        this.requiresNew.setPropagationBehavior(TransactionTemplate.PROPAGATION_REQUIRES_NEW);
    }

    /** Applique une opération ; @return le résultat APPLIED / ALREADY_APPLIED / ERROR. */
    public SyncService.PushResultDto apply(SyncService.PushOperationDto op, UUID workshopId, UUID userId) {
        if (op.payload() == null || op.payload().toString().getBytes(StandardCharsets.UTF_8).length > MAX_OPERATION_PAYLOAD_BYTES) {
            return new SyncService.PushResultDto(op.operationId(), "ERROR", "Charge utile absente ou supérieure à 64 Ko");
        }
        if (syncRepository.existsByOperationIdAndWorkshopId(op.operationId(), workshopId)) {
            return new SyncService.PushResultDto(op.operationId(), "ALREADY_APPLIED", "Opération déjà traitée");
        }
        try {
            requiresNew.executeWithoutResult(status -> {
                applyOperation(op);
                SyncOperation record = new SyncOperation();
                record.setOperationId(op.operationId());
                record.setWorkshopId(workshopId);
                record.setUserId(userId);
                record.setEntityType(op.entityType());
                record.setEntityId(op.entityId());
                record.setAction(op.action());
                record.setStatus("APPLIED");
                record.setClientTimestamp(op.clientTimestamp());
                syncRepository.save(record);
            });
            return new SyncService.PushResultDto(op.operationId(), "APPLIED", null);
        } catch (Exception ex) {
            log.warn("Échec de synchronisation pour l'opération {}", op.operationId(), ex);
            // L'erreur est contenue à cette opération : la transaction dédiée est
            // annulée, le reste du lot continue (et la transaction du lot non plus
            // n'est pas marquée rollback-only).
            return new SyncService.PushResultDto(op.operationId(), "ERROR", "Opération invalide ou impossible à appliquer");
        }
    }

    private void applyOperation(SyncService.PushOperationDto op) {
        try {
            switch (op.entityType()) {
            case "CUSTOMER" -> {
                CustomerRequest req = objectMapper.treeToValue(op.payload(), CustomerRequest.class);
                if ("CREATE".equalsIgnoreCase(op.action())) {
                    customerService.create(req);
                } else if ("UPDATE".equalsIgnoreCase(op.action())) {
                    customerService.update(op.entityId(), req);
                } else {
                    throw new IllegalArgumentException("Action CUSTOMER non supportée: " + op.action());
                }
            }
            case "ORDER" -> {
                if ("CREATE".equalsIgnoreCase(op.action())) {
                    CreateOrderRequest req = objectMapper.treeToValue(op.payload(), CreateOrderRequest.class);
                    orderService.create(req);
                } else if ("UPDATE_STATUS".equalsIgnoreCase(op.action())) {
                    UpdateOrderStatusRequest req = objectMapper.treeToValue(op.payload(), UpdateOrderStatusRequest.class);
                    orderService.updateStatus(op.entityId(), req.status());
                } else {
                    throw new IllegalArgumentException("Action ORDER non supportée: " + op.action());
                }
            }
            case "PAYMENT" -> {
                if ("CREATE".equalsIgnoreCase(op.action())) {
                    UUID orderId = UUID.fromString(op.payload().get("orderId").asText());
                    PaymentRequest req = objectMapper.treeToValue(op.payload(), PaymentRequest.class);
                    paymentService.recordPayment(orderId, req);
                } else {
                    throw new IllegalArgumentException("Action PAYMENT non supportée: " + op.action());
                }
            }
            case "APPOINTMENT" -> {
                if ("CREATE".equalsIgnoreCase(op.action())) {
                    AppointmentRequest req = objectMapper.treeToValue(op.payload(), AppointmentRequest.class);
                    // Conserve l'identifiant généré par le client (mode hors ligne) pour éviter les doublons
                    calendarService.createAppointment(req, op.entityId());
                } else if ("UPDATE_STATUS".equalsIgnoreCase(op.action())) {
                    var req = objectMapper.treeToValue(op.payload(), UpdateAppointmentStatusRequest.class);
                    calendarService.updateStatus(op.entityId(), req.status());
                } else {
                    throw new IllegalArgumentException("Action APPOINTMENT non supportée: " + op.action());
                }
            }
            case "MEASUREMENT" -> {
                if ("CREATE".equalsIgnoreCase(op.action())) {
                    // Need to create measurement for a customer
                    UUID customerId = UUID.fromString(op.payload().get("customerId").asText());
                    var req = objectMapper.treeToValue(op.payload(), MeasurementProfileRequest.class);
                    measurementService.create(customerId, req);
                } else {
                    throw new IllegalArgumentException("Action MEASUREMENT non supportée: " + op.action());
                }
            }
            case "MODEL" -> {
                if ("CREATE".equalsIgnoreCase(op.action())) {
                    var req = objectMapper.treeToValue(op.payload(), ClothingModelRequest.class);
                    modelService.create(req);
                } else {
                    throw new IllegalArgumentException("Action MODEL non supportée: " + op.action());
                }
            }
            default -> throw new IllegalArgumentException("Type d'entité non supporté: " + op.entityType());
            }
        } catch (Exception ex) {
            // Conversion en exception non vérifiée : l'appel au sein du modèle de
            // transaction permet d'intercepter le blocage dans le modèle de « catch (Exception) » d'« apply »
            throw new IllegalStateException("Opération de synchronisation invalide: " + ex.getMessage(), ex);
        }
    }
}
