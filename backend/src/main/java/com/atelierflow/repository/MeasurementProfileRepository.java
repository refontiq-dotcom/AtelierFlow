package com.atelierflow.repository;

import com.atelierflow.domain.MeasurementProfile;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface MeasurementProfileRepository extends JpaRepository<MeasurementProfile, UUID> {
    List<MeasurementProfile> findAllByWorkshopIdAndCustomerIdAndDeletedAtIsNullOrderByTakenAtDescCreatedAtDesc(UUID workshopId, UUID customerId);
    List<MeasurementProfile> findAllByWorkshopIdAndDeletedAtIsNullOrderByTakenAtDescCreatedAtDesc(UUID workshopId);
    Optional<MeasurementProfile> findByIdAndWorkshopIdAndDeletedAtIsNull(UUID id, UUID workshopId);
}
