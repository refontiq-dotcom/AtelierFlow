package com.atelierflow.service;

import com.atelierflow.domain.ClothingModel;
import com.atelierflow.dto.OperationDtos.ClothingModelRequest;
import com.atelierflow.dto.OperationDtos.ClothingModelResponse;
import com.atelierflow.repository.ClothingModelRepository;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ClothingModelService {

    private final ClothingModelRepository modelRepository;

    public ClothingModelService(ClothingModelRepository modelRepository) {
        this.modelRepository = modelRepository;
    }

    @Transactional(readOnly = true)
    public List<ClothingModelResponse> list() {
        UUID workshopId = TenantContext.requireWorkshopId();
        return modelRepository.findAllByWorkshopIdAndDeletedAtIsNullOrderByNameAsc(workshopId)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ClothingModelResponse create(ClothingModelRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        if (req.id() != null && modelRepository.existsById(req.id())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Identifiant de modèle déjà utilisé");
        }
        ClothingModel model = new ClothingModel();
        model.setId(req.id());
        model.setWorkshopId(workshopId);
        applyFields(model, req);
        return toResponse(modelRepository.save(model));
    }

    @Transactional
    public ClothingModelResponse update(UUID id, ClothingModelRequest req) {
        UUID workshopId = TenantContext.requireWorkshopId();
        ClothingModel model = modelRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(id, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Modèle introuvable"));
        applyFields(model, req);
        return toResponse(modelRepository.save(model));
    }

    @Transactional
    public void delete(UUID id) {
        UUID workshopId = TenantContext.requireWorkshopId();
        ClothingModel model = modelRepository.findByIdAndWorkshopIdAndDeletedAtIsNull(id, workshopId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Modèle introuvable"));
        model.setDeletedAt(Instant.now());
        modelRepository.save(model);
    }

    private void applyFields(ClothingModel m, ClothingModelRequest req) {
        m.setName(req.name().trim());
        m.setCategory(req.category().trim());
        m.setDescription(req.description());
        m.setFabricType(req.fabricType());
        m.setMakingInstructions(req.makingInstructions());
        m.setIndicativePrice(req.indicativePrice());
        m.setEstimatedHours(req.estimatedHours());
        m.setPhotoUrl(req.photoUrl());
    }

    private ClothingModelResponse toResponse(ClothingModel m) {
        return new ClothingModelResponse(
                m.getId(), m.getName(), m.getCategory(), m.getDescription(), m.getFabricType(),
                m.getMakingInstructions(), m.getIndicativePrice(), m.getEstimatedHours(),
                m.getPhotoUrl(), m.getCreatedAt()
        );
    }
}
