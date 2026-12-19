package com.atelierflow.web;

import com.atelierflow.service.AttachmentService;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
public class AttachmentController {
    private final AttachmentService attachmentService;

    public AttachmentController(AttachmentService attachmentService) {
        this.attachmentService = attachmentService;
    }

    @PostMapping("/files")
    @PreAuthorize("hasAnyRole('OWNER', 'ADMIN', 'PRODUCTION_MANAGER', 'TAILOR')")
    public ResponseEntity<Map<String, Object>> upload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "entityType", required = false) String entityType,
            @RequestParam(value = "entityId", required = false) UUID entityId,
            @RequestParam(value = "fileName", required = false) String fileName) {
        return ResponseEntity.ok(attachmentService.upload(file, entityType, entityId, fileName));
    }

    @GetMapping("/files/{id}")
    public ResponseEntity<Resource> read(@PathVariable UUID id) throws IOException {
        AttachmentService.AttachmentDelivery delivery = attachmentService.resolveForRead(id);
        if (delivery.temporaryUrl() != null) {
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create(delivery.temporaryUrl()))
                    .cacheControl(org.springframework.http.CacheControl.noStore())
                    .header("X-Content-Type-Options", "nosniff")
                    .build();
        }

        Path path = delivery.localPath();
        Resource resource = new FileSystemResource(path);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(delivery.contentType()))
                .header(HttpHeaders.CACHE_CONTROL, "private, no-store, no-cache, must-revalidate, max-age=0")
                .header("X-Content-Type-Options", "nosniff")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .header(HttpHeaders.EXPIRES, "0")
                .body(resource);
    }

    @GetMapping("/files/list")
    public List<Map<String, Object>> listForEntity(
            @RequestParam String entityType,
            @RequestParam UUID entityId) {
        return attachmentService.listForEntity(entityType, entityId);
    }
}
