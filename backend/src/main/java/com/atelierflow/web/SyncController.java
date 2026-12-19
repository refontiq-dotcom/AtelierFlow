package com.atelierflow.web;

import com.atelierflow.service.SyncService;
import com.atelierflow.service.SyncService.PullResponseDto;
import com.atelierflow.service.SyncService.PushOperationDto;
import com.atelierflow.service.SyncService.PushResultDto;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import org.springframework.validation.annotation.Validated;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Validated
@RequestMapping("/api/v1/sync")
public class SyncController {

    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping("/push")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER', 'TAILOR')")
    public List<PushResultDto> push(@Valid @RequestBody @NotEmpty @Size(max = 100, message = "Un lot ne peut pas dépasser 100 opérations") List<@Valid PushOperationDto> operations) {
        return syncService.pushOperations(operations);
    }

    @GetMapping("/pull")
    public PullResponseDto pull() {
        return syncService.pull();
    }
}
