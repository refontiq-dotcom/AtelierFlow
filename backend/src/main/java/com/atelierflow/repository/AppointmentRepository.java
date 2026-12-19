package com.atelierflow.repository;

import com.atelierflow.domain.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AppointmentRepository extends JpaRepository<Appointment, UUID> {
    List<Appointment> findAllByWorkshopIdOrderByScheduledAtAsc(UUID workshopId);
    Optional<Appointment> findByIdAndWorkshopId(UUID id, UUID workshopId);
}
