package com.atelierflow.repository;

import com.atelierflow.domain.Order;
import com.atelierflow.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OrderRepository extends JpaRepository<Order, UUID> {
    List<Order> findAllByWorkshopIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID workshopId);
    List<Order> findAllByWorkshopIdAndStatusAndDeletedAtIsNullOrderByDueDateAsc(UUID workshopId, OrderStatus status);
    List<Order> findAllByWorkshopIdAndCustomerIdAndDeletedAtIsNullOrderByCreatedAtDesc(UUID workshopId, UUID customerId);
    Optional<Order> findByIdAndWorkshopIdAndDeletedAtIsNull(UUID id, UUID workshopId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.id = :id AND o.workshopId = :workshopId AND o.deletedAt IS NULL")
    Optional<Order> findByIdAndWorkshopIdAndDeletedAtIsNullForUpdate(@Param("id") UUID id, @Param("workshopId") UUID workshopId);
    long countByWorkshopId(UUID workshopId);
}
