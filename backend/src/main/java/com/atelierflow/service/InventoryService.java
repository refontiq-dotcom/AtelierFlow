package com.atelierflow.service;

import com.atelierflow.domain.InventoryItem;
import com.atelierflow.domain.MovementType;
import com.atelierflow.domain.StockMovement;
import com.atelierflow.dto.AtelierDtos.*;
import com.atelierflow.repository.InventoryItemRepository;
import com.atelierflow.repository.StockMovementRepository;
import com.atelierflow.repository.OrderRepository;
import com.atelierflow.domain.Order;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class InventoryService {

    private final InventoryItemRepository itemRepository;
    private final StockMovementRepository movementRepository;
    private final OrderRepository orderRepository;

    public InventoryService(InventoryItemRepository itemRepository, StockMovementRepository movementRepository, OrderRepository orderRepository) {
        this.itemRepository = itemRepository;
        this.movementRepository = movementRepository;
        this.orderRepository = orderRepository;
    }

    @Transactional(readOnly = true)
    public List<InventoryItemResponse> listItems() {
        UUID workshopId = TenantContext.requireWorkshopId();
        return itemRepository.findAllByWorkshopIdAndDeletedAtIsNullOrderByNameAsc(workshopId)
                .stream()
                .map(this::toItemResponse)
                .toList();
    }

    @Transactional
    public InventoryItemResponse createItem(InventoryItemRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        InventoryItem item = new InventoryItem();
        item.setWorkshopId(workshopId);
        item.setName(req.name().trim());
        item.setCategory(req.category().trim());
        item.setUnit(req.unit() != null && !req.unit().isBlank() ? req.unit().trim() : "unité");
        item.setQuantity(req.quantity());
        item.setAlertThreshold(req.alertThreshold());
        return toItemResponse(itemRepository.save(item));
    }

    @Transactional
    public InventoryItemResponse recordMovement(UUID itemId, StockMovementRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID userId = TenantContext.requireUserId();

        InventoryItem item = itemRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(itemId, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Article en stock introuvable"));

        if (req.orderId() != null) {
            orderRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(req.orderId(), workshopId)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Commande introuvable"));
        }

        BigDecimal updatedQty = req.movementType() == MovementType.IN
                ? item.getQuantity().add(req.quantity())
                : item.getQuantity().subtract(req.quantity());

        if (updatedQty.compareTo(BigDecimal.ZERO) < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Stock insuffisant pour cette sortie");
        }

        item.setQuantity(updatedQty);
        itemRepository.save(item);

        StockMovement movement = new StockMovement();
        movement.setWorkshopId(workshopId);
        movement.setInventoryItem(item);
        movement.setMovementType(req.movementType());
        movement.setQuantity(req.quantity());
        movement.setOrderId(req.orderId());
        movement.setReason(req.reason());
        movement.setRecordedByUserId(userId);
        movementRepository.save(movement);

        return toItemResponse(item);
    }

    @Transactional(readOnly = true)
    public List<StockMovementResponse> listMovements(UUID itemId) {
        UUID workshopId = TenantContext.requireWorkshopId();
        return movementRepository.findAllByWorkshopIdAndInventoryItemIdOrderByCreatedAtDesc(workshopId, itemId)
                .stream()
                .map(m -> new StockMovementResponse(
                        m.getId(), m.getMovementType(), m.getQuantity(), m.getOrderId(), m.getReason(), m.getCreatedAt()
                ))
                .toList();
    }

    private InventoryItemResponse toItemResponse(InventoryItem i) {
        boolean lowStock = i.getQuantity().compareTo(i.getAlertThreshold()) <= 0;
        return new InventoryItemResponse(
                i.getId(), i.getName(), i.getCategory(), i.getUnit(), i.getQuantity(), i.getAlertThreshold(), lowStock
        );
    }
}
