package com.atelierflow.repository;

import com.atelierflow.domain.StockMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface StockMovementRepository extends JpaRepository<StockMovement, UUID> {
    List<StockMovement> findAllByWorkshopIdAndInventoryItemIdOrderByCreatedAtDesc(UUID workshopId, UUID inventoryItemId);
}
