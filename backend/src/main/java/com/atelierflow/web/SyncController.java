package com.atelierflow.web;

import com.atelierflow.service.SyncService;
import com.atelierflow.service.SyncService.PullResponseDto;
import com.atelierflow.service.SyncService.PushOperationDto;
import com.atelierflow.service.SyncService.PushResultDto;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/sync")
public class SyncController {

    private final SyncService syncService;

    public SyncController(SyncService syncService) {
        this.syncService = syncService;
    }

    @PostMapping("/push")
    public List<PushResultDto> push(@RequestBody List<PushOperationDto> operations) {
        return syncService.pushOperations(operations);
    }

    @GetMapping("/pull")
    public PullResponseDto pull() {
        return syncService.pull();
    }
}
