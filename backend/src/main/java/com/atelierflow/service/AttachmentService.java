package com.atelierflow.service;

import com.atelierflow.domain.Attachment;
import com.atelierflow.repository.AttachmentRepository;
import com.atelierflow.security.TenantContext;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class AttachmentService {
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/heic"
    );
    private static final long MAX_SIZE_BYTES = 8L * 1024 * 1024;

    private final AttachmentRepository attachmentRepository;
    private final AttachmentStorage attachmentStorage;

    public AttachmentService(AttachmentRepository attachmentRepository, AttachmentStorage attachmentStorage) {
        this.attachmentRepository = attachmentRepository;
        this.attachmentStorage = attachmentStorage;
    }

    @Transactional
    public Map<String, Object> upload(MultipartFile file, String entityType, UUID entityId, String fileName) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fichier vide");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Fichier trop volumineux (max 8 Mo)");
        }

        String contentType = file.getContentType() != null
                ? file.getContentType().toLowerCase(Locale.ROOT) : "";
        if (!ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "Seules les images JPEG, PNG, WEBP ou HEIC sont acceptées");
        }
        try {
            if (!hasValidImageSignature(file, contentType)) {
                throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                        "Le contenu du fichier ne correspond pas au format d'image annoncé");
            }
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Impossible de lire le fichier envoyé", e);
        }

        UUID workshopId = TenantContext.requireWorkshopId();
        UUID id = UUID.randomUUID();
        String safeName = (fileName != null && !fileName.isBlank()) ? fileName.trim() : "photo";
        if (safeName.length() > 255 || safeName.chars().anyMatch(Character::isISOControl)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nom de fichier invalide");
        }

        String extension = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/heic" -> ".heic";
            default -> throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Format d'image non accepté");
        };
        String storagePath;
        try {
            storagePath = attachmentStorage.store(file.getBytes(), workshopId, id, extension);
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Échec de l'enregistrement du fichier", e);
        }

        String normalizedEntityType = entityType != null && !entityType.isBlank()
                ? entityType.trim().toUpperCase(Locale.ROOT) : "GENERIC";
        if (normalizedEntityType.length() > 60) {
            attachmentStorage.delete(storagePath);
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type de pièce jointe invalide");
        }

        Attachment attachment = new Attachment();
        attachment.setId(id);
        attachment.setWorkshopId(workshopId);
        attachment.setEntityType(normalizedEntityType);
        attachment.setEntityId(entityId != null ? entityId : id);
        attachment.setFileName(safeName);
        attachment.setContentType(contentType);
        attachment.setStoragePath(storagePath);
        attachment.setSizeBytes(file.getSize());

        try {
            attachmentRepository.saveAndFlush(attachment);
        } catch (RuntimeException e) {
            attachmentStorage.delete(storagePath);
            throw e;
        }

        return Map.of(
                "id", id.toString(),
                "url", "/api/v1/files/" + id,
                "fileName", safeName,
                "sizeBytes", file.getSize()
        );
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listForEntity(String entityType, UUID entityId) {
        UUID workshopId = TenantContext.requireWorkshopId();
        String normalizedType = entityType.trim().toUpperCase(Locale.ROOT);
        return attachmentRepository.findByWorkshopIdAndEntityTypeAndEntityId(workshopId, normalizedType, entityId)
                .stream()
                .map(a -> Map.<String, Object>of(
                        "id", a.getId().toString(),
                        "url", "/api/v1/files/" + a.getId(),
                        "fileName", a.getFileName(),
                        "contentType", a.getContentType(),
                        "sizeBytes", a.getSizeBytes()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public AttachmentDelivery resolveForRead(UUID id) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Attachment attachment = attachmentRepository.findById(id)
                .filter(a -> a.getWorkshopId().equals(workshopId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier introuvable"));

        try {
            Optional<String> temporaryUrl = attachmentStorage.temporaryAccessUrl(attachment.getStoragePath());
            if (temporaryUrl.isPresent()) {
                return new AttachmentDelivery(null, temporaryUrl.get(), attachment.getContentType());
            }
            Path path = attachmentStorage.resolveLocalPath(attachment.getStoragePath());
            return new AttachmentDelivery(path, null, attachment.getContentType());
        } catch (RuntimeException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier introuvable");
        }
    }

    private boolean hasValidImageSignature(MultipartFile file, String contentType) throws IOException {
        try (InputStream input = file.getInputStream()) {
            byte[] header = input.readNBytes(12);
            return switch (contentType) {
                case "image/jpeg" -> header.length >= 3
                        && (header[0] & 0xFF) == 0xFF && (header[1] & 0xFF) == 0xD8 && (header[2] & 0xFF) == 0xFF;
                case "image/png" -> header.length >= 8
                        && (header[0] & 0xFF) == 0x89 && header[1] == 'P' && header[2] == 'N' && header[3] == 'G'
                        && header[4] == 0x0D && header[5] == 0x0A && header[6] == 0x1A && header[7] == 0x0A;
                case "image/webp" -> header.length >= 12
                        && new String(header, 0, 4, StandardCharsets.US_ASCII).equals("RIFF")
                        && new String(header, 8, 4, StandardCharsets.US_ASCII).equals("WEBP");
                case "image/heic" -> header.length >= 12
                        && new String(header, 4, 4, StandardCharsets.US_ASCII).equals("ftyp")
                        && Set.of("heic", "heix", "hevc", "hevx", "mif1", "msf1")
                        .contains(new String(header, 8, 4, StandardCharsets.US_ASCII));
                default -> false;
            };
        }
    }

    public record AttachmentDelivery(Path localPath, String temporaryUrl, String contentType) { }
}
