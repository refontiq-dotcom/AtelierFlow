package com.atelierflow.service;

import com.atelierflow.domain.Order;
import com.atelierflow.domain.Payment;
import com.atelierflow.dto.OperationDtos.PaymentRequest;
import com.atelierflow.dto.OperationDtos.PaymentResponse;
import com.atelierflow.repository.OrderRepository;
import com.atelierflow.repository.PaymentRepository;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.UUID;

@Service
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final OrderRepository orderRepository;
    private final AuditService auditService;

    public PaymentService(PaymentRepository paymentRepository, OrderRepository orderRepository, AuditService auditService) {
        this.paymentRepository = paymentRepository;
        this.orderRepository = orderRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> listByOrder(UUID orderId) {
        UUID workshopId = TenantContext.requireWorkshopId();
        orderRepository.findByIdAndWorkshopIdAndDeletedAtIsNullForUpdate(orderId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable"));
        return paymentRepository.findAllByWorkshopIdAndOrderIdOrderByPaidAtDesc(workshopId, orderId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public PaymentResponse recordPayment(UUID orderId, PaymentRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID userId = TenantContext.requireUserId();

        Order order = orderRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(orderId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable"));

        if (req.id() != null && paymentRepository.existsById(req.id())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Identifiant de paiement déjà utilisé");
        }

        long paidSoFar = paymentRepository.sumPaidByOrder(workshopId, orderId);
        long remainingBalance = Math.max(0, order.getAgreedPrice() - paidSoFar);
        if (req.amount() > remainingBalance) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le paiement dépasse le solde restant de la commande");
        }

        Payment payment = new Payment();
        payment.setId(req.id());
        payment.setWorkshopId(workshopId);
        payment.setOrder(order);
        payment.setAmount(req.amount());
        payment.setPaymentMethod(req.paymentMethod());
        payment.setCustomMethodLabel(req.customMethodLabel());
        payment.setRecordedByUserId(userId);
        payment.setNotes(req.notes());
        payment = paymentRepository.save(payment);

        auditService.log(workshopId, userId, "PAYMENT_RECORDED", "Order", order.getId(),
                "Montant: " + req.amount() + " XOF (" + req.paymentMethod() + ")");
        return toResponse(payment);
    }

    private PaymentResponse toResponse(Payment p) {
        return new PaymentResponse(
                p.getId(), p.getOrder().getId(), p.getAmount(),
                p.getPaymentMethod(), p.getCustomMethodLabel(), p.getPaidAt(), p.getNotes()
        );
    }
}
