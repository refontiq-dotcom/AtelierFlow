package com.atelierflow.repository;

import com.atelierflow.domain.Attachment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AttachmentRepository extends JpaRepository<Attachment, UUID> {

    List<Attachment> findByWorkshopIdAndEntityTypeAndEntityId(UUID workshopId, String entityType, UUID entityId);

    List<Attachment> findByWorkshopIdOrderByCreatedAtDesc(UUID workshopId);
}
