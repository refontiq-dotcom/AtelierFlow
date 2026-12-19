package com.atelierflow.repository;

import com.atelierflow.domain.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InventoryItemRepository extends JpaRepository<InventoryItem, UUID> {
    List<InventoryItem> findAllByWorkshopIdAndDeletedAtIsNullOrderByNameAsc(UUID workshopId);
    Optional<InventoryItem> findByIdAndWorkshopIdAndDeletedAtIsNull(UUID id, UUID workshopId);
}
