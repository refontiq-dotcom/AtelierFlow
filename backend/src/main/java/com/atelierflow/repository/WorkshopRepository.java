package com.atelierflow.repository;

import com.atelierflow.domain.Workshop;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface WorkshopRepository extends JpaRepository<Workshop, UUID> {
}
