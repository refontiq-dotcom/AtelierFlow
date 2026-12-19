package com.atelierflow.repository;

import com.atelierflow.domain.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface PaymentRepository extends JpaRepository<Payment, UUID> {
    List<Payment> findAllByWorkshopIdAndOrderIdOrderByPaidAtDesc(UUID workshopId, UUID orderId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.workshopId = :workshopId AND p.order.id = :orderId")
    long sumPaidByOrder(@Param("workshopId") UUID workshopId, @Param("orderId") UUID orderId);

    @Query("SELECT COALESCE(SUM(p.amount), 0) FROM Payment p WHERE p.workshopId = :workshopId")
    long sumAllByWorkshop(@Param("workshopId") UUID workshopId);
}
