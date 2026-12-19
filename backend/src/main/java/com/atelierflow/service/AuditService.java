package com.atelierflow.service;

import com.atelierflow.domain.AuditLog;
import com.atelierflow.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void log(UUID workshopId, UUID userId, String action, String targetType, UUID targetId, String details) {
        AuditLog entry = new AuditLog();
        entry.setWorkshopId(workshopId);
        entry.setUserId(userId);
        entry.setAction(action);
        entry.setTargetType(targetType);
        entry.setTargetId(targetId);
        entry.setDetails(details);
        auditLogRepository.save(entry);
    }
}
