package com.atelierflow.service;

import com.atelierflow.domain.Workshop;
import com.atelierflow.dto.WorkshopDtos.UpdateWorkshopRequest;
import com.atelierflow.dto.WorkshopDtos.WorkshopResponse;
import com.atelierflow.repository.WorkshopRepository;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.UUID;

@Service
public class WorkshopService {

    private final WorkshopRepository workshopRepository;
    private final AuditService auditService;

    public WorkshopService(WorkshopRepository workshopRepository, AuditService auditService) {
        this.workshopRepository = workshopRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public WorkshopResponse getCurrentWorkshop() {
        UUID workshopId = TenantContext.requireWorkshopId();
        Workshop workshop = workshopRepository.findById(workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Atelier introuvable"));
        return toResponse(workshop);
    }

    @Transactional
    public WorkshopResponse updateCurrentWorkshop(UpdateWorkshopRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        UUID userId = TenantContext.requireUserId();
        Workshop workshop = workshopRepository.findById(workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Atelier introuvable"));

        if (req.name() != null && !req.name().isBlank()) workshop.setName(req.name().trim());
        if (req.phone() != null) workshop.setPhone(req.phone().trim());
        if (req.address() != null) workshop.setAddress(req.address().trim());
        if (req.city() != null && !req.city().isBlank()) workshop.setCity(req.city().trim());
        if (req.defaultUiMode() != null) workshop.setDefaultUiMode(req.defaultUiMode());

        workshop = workshopRepository.save(workshop);
        auditService.log(workshopId, userId, "WORKSHOP_UPDATED", "Workshop", workshopId, null);
        return toResponse(workshop);
    }

    private WorkshopResponse toResponse(Workshop w) {
        return new WorkshopResponse(
                w.getId(), w.getName(), w.getPhone(), w.getAddress(),
                w.getCity(), w.getCurrency(), w.getDefaultUiMode(), w.getUpdatedAt()
        );
    }
}
