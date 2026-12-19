package com.atelierflow.repository;

import com.atelierflow.domain.ProductionTask;
import com.atelierflow.domain.TaskStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ProductionTaskRepository extends JpaRepository<ProductionTask, UUID> {
    List<ProductionTask> findAllByWorkshopIdOrderByDisplayOrderAscCreatedAtAsc(UUID workshopId);
    List<ProductionTask> findAllByWorkshopIdAndStatusOrderByDueDateAsc(UUID workshopId, TaskStatus status);
    Optional<ProductionTask> findByIdAndWorkshopId(UUID id, UUID workshopId);
}
