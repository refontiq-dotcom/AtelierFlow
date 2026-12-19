package com.atelierflow.service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Optional;
import java.util.UUID;

/**
 * Storage boundary for workshop attachments.
 * Implementations must never expose an asset before the caller has checked tenant ownership.
 */
public interface AttachmentStorage {
    String store(byte[] content, UUID workshopId, UUID attachmentId, String extension) throws IOException;
    void delete(String storagePath);
    Optional<String> temporaryAccessUrl(String storagePath);
    Path resolveLocalPath(String storagePath);
}
