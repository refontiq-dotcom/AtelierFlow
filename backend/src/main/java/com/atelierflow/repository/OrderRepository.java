package com.atelierflow.repository;

import com.atelierflow.domain.Order;
import com.atelierflow.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findAllByWorkshopIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID workshopId);
    List<Order> findAllByWorkshopIdAndStatusAndDeletedAtIsNullOrderByDueDateAsc(UUID workshopId, OrderStatus status);
    List<Order> findAllByWorkshopIdAndCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID workshopId, UUID customerId);
    Optional<Order> findByIdAndWorkshopIdAndDeletedAtIsNull(UUID id, UUID workshopId);
    long countByWorkshopId(UUID workshopId);
}
