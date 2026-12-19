package com.atelierflow.web;

import com.atelierflow.dto.AtelierDtos.CreateTaskRequest;
import com.atelierflow.dto.AtelierDtos.TaskResponse;
import com.atelierflow.dto.AtelierDtos.UpdateTaskRequest;
import com.atelierflow.service.ProductionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/production/tasks")
public class ProductionController {

    private final ProductionService productionService;

    public ProductionController(ProductionService productionService) {
        this.productionService = productionService;
    }

    @GetMapping
    public List<TaskResponse> list() {
        return productionService.listTasks();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER')")
    public ResponseEntity<TaskResponse> create(@Valid @RequestBody CreateTaskRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(productionService.createTask(req));
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER', 'TAILOR')")
    public TaskResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateTaskRequest req) {
        return productionService.updateTask(id, req);
    }
}
