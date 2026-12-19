package com.atelierflow.repository;

import com.atelierflow.domain.ClothingModel;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ClothingModelRepository extends JpaRepository<ClothingModel, UUID> {
    List<ClothingModel> findAllByWorkshopIdAndDeletedAtIsNullOrderByNameAsc(UUID workshopId);
    Optional<ClothingModel> findByIdAndWorkshopIdAndDeletedAtIsNull(UUID id, UUID workshopId);
}
