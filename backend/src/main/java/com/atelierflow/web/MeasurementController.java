package com.atelierflow.web;

import com.atelierflow.dto.OperationDtos.MeasurementProfileRequest;
import com.atelierflow.dto.OperationDtos.MeasurementProfileResponse;
import com.atelierflow.service.MeasurementService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class MeasurementController {

    private final MeasurementService measurementService;

    public MeasurementController(MeasurementService measurementService) {
        this.measurementService = measurementService;
    }

    @GetMapping("/customers/{customerId}/measurements")
    public List<MeasurementProfileResponse> listByCustomer(@PathVariable UUID customerId) {
        return measurementService.listByCustomer(customerId);
    }

    @PostMapping("/customers/{customerId}/measurements")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER', 'TAILOR')")
    public ResponseEntity<MeasurementProfileResponse> create(
            @PathVariable UUID customerId,
            @Valid @RequestBody MeasurementProfileRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(measurementService.create(customerId, req));
    }

    @PatchMapping("/measurements/{profileId}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER', 'TAILOR')")
    public MeasurementProfileResponse update(
            @PathVariable UUID profileId,
            @Valid @RequestBody MeasurementProfileRequest req) {
        return measurementService.update(profileId, req);
    }

    @PostMapping("/measurements/{profileId}/duplicate")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER', 'TAILOR')")
    public ResponseEntity<MeasurementProfileResponse> duplicate(@PathVariable UUID profileId) {
        return ResponseEntity.status(HttpStatus.CREATED).body(measurementService.duplicate(profileId));
    }
}
