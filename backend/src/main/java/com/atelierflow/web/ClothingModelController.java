package com.atelierflow.web;

import com.atelierflow.dto.OperationDtos.ClothingModelRequest;
import com.atelierflow.dto.OperationDtos.ClothingModelResponse;
import com.atelierflow.service.ClothingModelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/models")
public class ClothingModelController {

    private final ClothingModelService modelService;

    public ClothingModelController(ClothingModelService modelService) {
        this.modelService = modelService;
    }

    @GetMapping
    public List<ClothingModelResponse> list() {
        return modelService.list();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER', 'TAILOR')")
    public ResponseEntity<ClothingModelResponse> create(@Valid @RequestBody ClothingModelRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(modelService.create(req));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER')")
    public ClothingModelResponse update(@PathVariable UUID id, @Valid @RequestBody ClothingModelRequest req) {
        return modelService.update(id, req);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public void delete(@PathVariable UUID id) {
        modelService.delete(id);
    }
}
