package com.atelierflow.service;

import com.atelierflow.domain.*;
import com.atelierflow.dto.OperationDtos.*;
import com.atelierflow.repository.*;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderRepository orderRepository;
    private final CustomerRepository customerRepository;
    private final ClothingModelRepository modelRepository;
    private final MeasurementProfileRepository profileRepository;
    private final UserRepository userRepository;
    private final PaymentRepository paymentRepository;

    public OrderService(
            OrderRepository orderRepository,
            CustomerRepository customerRepository,
            ClothingModelRepository modelRepository,
            MeasurementProfileRepository profileRepository,
            UserRepository userRepository,
            PaymentRepository paymentRepository) {
        this.orderRepository = orderRepository;
        this.customerRepository = customerRepository;
        this.modelRepository = modelRepository;
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(OrderStatus status, UUID customerId) {
        UUID workshopId = TenantContext.requireWorkshopId();
        List<Order> orders;
        if (customerId != null) {
            orders = orderRepository.findAllByWorkshopIdAndCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(workshopId, customerId);
        } else if (status != null) {
            orders = orderRepository.findAllByWorkshopIdAndStatusAndDeletedAtIsNullOrderByDueDateAsc(workshopId, status);
        } else {
            orders = orderRepository.findAllByWorkshopIdAndDeletedAtIsNullOrderByCreatedAtDesc(workshopId);
        }
        return orders.stream().map(o -> toResponse(o, workshopId)).toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getById(UUID orderId) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Order order = orderRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(orderId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable"));
        return toResponse(order, workshopId);
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID userId = TenantContext.requireUserId();

        if (req.initialDeposit() != null && req.initialDeposit() > req.agreedPrice()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'acompte initial ne peut pas dépasser le prix convenu");
        }

        Customer customer = customerRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(req.customerId(), workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable"));

        if (req.id() != null && orderRepository.existsById(req.id())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Identifiant de commande déjà utilisé");
        }
        Order order = new Order();
        order.setId(req.id());
        order.setWorkshopId(workshopId);
        order.setCustomer(customer);
        order.setOrderNumber(generateOrderNumber(workshopId));
        order.setStatus(OrderStatus.NEW);
        order.setAgreedPrice(req.agreedPrice());
        order.setDueDate(req.dueDate());
        order.setSpecialInstructions(req.specialInstructions());
        order.setReferencePhotoUrl(req.referencePhotoUrl());

        if (req.assignedToUserId() != null) {
            User assignee = userRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(req.assignedToUserId(), workshopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Employé introuvable"));
            order.setAssignedToUser(assignee);
        }

        if (req.items() != null) {
            for (OrderItemRequest itemReq : req.items()) {
                OrderItem item = new OrderItem();
                item.setOrder(order);
                item.setGarmentLabel(itemReq.garmentLabel().trim());
                item.setQuantity(itemReq.quantity());
                item.setUnitPrice(itemReq.unitPrice());
                item.setNotes(itemReq.notes());

                if (itemReq.clothingModelId() != null) {
                    ClothingModel model = modelRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(itemReq.clothingModelId(), workshopId)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Modèle introuvable"));
                    item.setClothingModel(model);
                }
                if (itemReq.measurementProfileId() != null) {
                    MeasurementProfile profile = profileRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(itemReq.measurementProfileId(), workshopId)
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Profil de mensurations introuvable"));
                    if (!profile.getCustomer().getId().equals(customer.getId())) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le profil de mensurations ne correspond pas au client de la commande");
                    }
                    item.setMeasurementProfile(profile);
                }
                order.getItems().add(item);
            }
        }

        order = orderRepository.save(order);

        if (req.initialDeposit() != null && req.initialDeposit() > 0) {
            Payment deposit = new Payment();
            deposit.setWorkshopId(workshopId);
            deposit.setOrder(order);
            deposit.setAmount(req.initialDeposit());
            deposit.setPaymentMethod(req.depositMethod() != null ? req.depositMethod() : PaymentMethod.CASH);
            deposit.setRecordedByUserId(userId);
            deposit.setNotes("Acompte initial");
            paymentRepository.save(deposit);
        }

        return toResponse(order, workshopId);
    }

    @Transactional
    public OrderResponse updateStatus(UUID orderId, OrderStatus newStatus) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Order order = orderRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(orderId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable"));
        order.setStatus(newStatus);
        return toResponse(orderRepository.save(order), workshopId);
    }

    @Transactional
    public void delete(UUID orderId) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Order order = orderRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(orderId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable"));
        order.setDeletedAt(Instant.now());
        orderRepository.save(order);
    }

    private String generateOrderNumber(UUID workshopId) {
        long next = orderRepository.countByWorkshopId(workshopId) + 1;
        return String.format("AF-%06d", next);
    }

    private OrderResponse toResponse(Order o, UUID workshopId) {
        long totalPaid = paymentRepository.sumPaidByOrder(workshopId, o.getId());
        long remaining = Math.max(0, o.getAgreedPrice() - totalPaid);
        List<OrderItemResponse> itemDtos = o.getItems().stream()
                .map(i -> new OrderItemResponse(
                        i.getId(),
                        i.getClothingModel() != null ? i.getClothingModel().getId() : null,
                        i.getMeasurementProfile() != null ? i.getMeasurementProfile().getId() : null,
                        i.getGarmentLabel(),
                        i.getQuantity(),
                        i.getUnitPrice(),
                        i.getNotes()
                ))
                .toList();

        return new OrderResponse(
                o.getId(),
                o.getOrderNumber(),
                o.getCustomer().getId(),
                o.getCustomer().getFullName(),
                o.getCustomer().getPhone(),
                o.getStatus(),
                o.getAgreedPrice(),
                totalPaid,
                remaining,
                o.getDueDate(),
                o.getSpecialInstructions(),
                o.getAssignedToUser() != null ? o.getAssignedToUser().getId() : null,
                o.getAssignedToUser() != null ? o.getAssignedToUser().getFullName() : null,
                o.getReferencePhotoUrl(),
                itemDtos,
                o.getCreatedAt(),
                o.getUpdatedAt()
        );
    }
}
