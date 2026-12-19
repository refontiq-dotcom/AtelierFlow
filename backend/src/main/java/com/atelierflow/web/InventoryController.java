package com.atelierflow.web;

import com.atelierflow.dto.AtelierDtos.*;
import com.atelierflow.service.InventoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @GetMapping
    public List<InventoryItemResponse> listItems() {
        return inventoryService.listItems();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER')")
    public ResponseEntity<InventoryItemResponse> createItem(@Valid @RequestBody InventoryItemRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(inventoryService.createItem(req));
    }

    @PostMapping("/{id}/movements")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER', 'TAILOR')")
    public InventoryItemResponse recordMovement(
            @PathVariable UUID id,
            @Valid @RequestBody StockMovementRequest req) {
        return inventoryService.recordMovement(id, req);
    }

    @GetMapping("/{id}/movements")
    public List<StockMovementResponse> listMovements(@PathVariable UUID id) {
        return inventoryService.listMovements(id);
    }
}
