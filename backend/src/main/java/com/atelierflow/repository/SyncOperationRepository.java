package com.atelierflow.repository;

import com.atelierflow.domain.SyncOperation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface SyncOperationRepository extends JpaRepository<SyncOperation, UUID> {
    boolean existsByOperationIdAndWorkshopId(UUID operationId, UUID workshopId);
}
