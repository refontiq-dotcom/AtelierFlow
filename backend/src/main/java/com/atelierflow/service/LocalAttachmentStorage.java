package com.atelierflow.service;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Optional;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "atelierflow.storage.provider", havingValue = "local", matchIfMissing = true)
public class LocalAttachmentStorage implements AttachmentStorage {
    private final Path uploadRoot;

    public LocalAttachmentStorage(@Value("${atelierflow.storage.upload-dir:./uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Override
    public String store(byte[] content, UUID workshopId, UUID attachmentId, String extension) throws IOException {
        Path workshopDirectory = uploadRoot.resolve(workshopId.toString()).normalize();
        Path target = workshopDirectory.resolve(attachmentId + extension).normalize();
        if (!target.startsWith(workshopDirectory)) {
            throw new IOException("Invalid attachment path");
        }
        Files.createDirectories(workshopDirectory);
        Files.write(target, content);
        return target.toString();
    }

    @Override
    public void delete(String storagePath) {
        try {
            Files.deleteIfExists(Paths.get(storagePath).toAbsolutePath().normalize());
        } catch (IOException ignored) {
            // Best-effort cleanup; the original operation remains the primary failure.
        }
    }

    @Override
    public Optional<String> temporaryAccessUrl(String storagePath) {
        return Optional.empty();
    }

    @Override
    public Path resolveLocalPath(String storagePath) {
        Path path = Paths.get(storagePath).toAbsolutePath().normalize();
        try {
            Path realRoot = uploadRoot.toRealPath();
            Path realPath = path.toRealPath();
            if (!realPath.startsWith(realRoot) || !Files.isRegularFile(realPath)) {
                throw new IllegalArgumentException("Attachment path is outside the storage root");
            }
            return realPath;
        } catch (IOException e) {
            throw new IllegalArgumentException("Attachment not found", e);
        }
    }
}
