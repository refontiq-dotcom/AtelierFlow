package com.atelierflow.web;

import com.atelierflow.dto.WorkshopDtos.UpdateWorkshopRequest;
import com.atelierflow.dto.WorkshopDtos.WorkshopResponse;
import com.atelierflow.service.WorkshopService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/workshop")
public class WorkshopController {

    private final WorkshopService workshopService;

    public WorkshopController(WorkshopService workshopService) {
        this.workshopService = workshopService;
    }

    @GetMapping
    public WorkshopResponse getCurrent() {
        return workshopService.getCurrentWorkshop();
    }

    @PatchMapping
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN')")
    public WorkshopResponse updateCurrent(@Valid @RequestBody UpdateWorkshopRequest req) {
        return workshopService.updateCurrentWorkshop(req);
    }
}
