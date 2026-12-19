package com.atelierflow.service;

import com.atelierflow.domain.Attachment;
import com.atelierflow.repository.AttachmentRepository;
import com.atelierflow.security.TenantContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class AttachmentService {

    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "image/heic"
    );
    private static final long MAX_SIZE_BYTES = 8L * 1024 * 1024; // 8 Mo

    private final AttachmentRepository attachmentRepository;
    private final Path uploadRoot;

    public AttachmentService(AttachmentRepository attachmentRepository,
                             @Value("${atelierflow.storage.upload-dir}") String uploadDir) {
        this.attachmentRepository = attachmentRepository;
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
    }

    @Transactional
    public Map<String, Object> upload(MultipartFile file, String entityType, UUID entityId, String fileName) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Fichier vide");
        }
        if (file.getSize() > MAX_SIZE_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "Fichier trop volumineux (max 8 Mo)");
        }
        String contentType = file.getContentType() != null ? file.getContentType().toLowerCase(Locale.ROOT) : "";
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

        // L'extension est déterminée par le type MIME autorisé, jamais par le nom fourni par le client.
        String extension = switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            case "image/heic" -> ".heic";
            default -> throw new ResponseStatusException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Format d'image non accepté");
        };
        Path workshopDirectory = uploadRoot.resolve(workshopId.toString()).normalize();
        Path target = workshopDirectory.resolve(id + extension).normalize();
        if (!target.startsWith(workshopDirectory)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Chemin de fichier invalide");
        }

        try {
            Files.createDirectories(workshopDirectory);
            file.transferTo(target);
        } catch (IOException e) {
            try { Files.deleteIfExists(target); } catch (IOException cleanupError) { e.addSuppressed(cleanupError); }
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Échec de l'enregistrement du fichier", e);
        }

        Attachment attachment = new Attachment();
        attachment.setId(id);
        attachment.setWorkshopId(workshopId);
        String normalizedEntityType = entityType != null && !entityType.isBlank()
                ? entityType.trim().toUpperCase(Locale.ROOT) : "GENERIC";
        if (normalizedEntityType.length() > 60) {
            try { Files.deleteIfExists(target); } catch (IOException ignored) { }
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Type de pièce jointe invalide");
        }
        attachment.setEntityType(normalizedEntityType);
        attachment.setEntityId(entityId != null ? entityId : id);
        attachment.setFileName(safeName);
        attachment.setContentType(contentType);
        attachment.setStoragePath(target.toString());
        attachment.setSizeBytes(file.getSize());
        try {
            attachmentRepository.saveAndFlush(attachment);
        } catch (RuntimeException e) {
            try { Files.deleteIfExists(target); } catch (IOException cleanupError) { e.addSuppressed(cleanupError); }
            throw e;
        }

        return Map.of(
                "id", attachment.getId().toString(),
                "url", "/api/v1/files/" + id,
                "fileName", safeName,
                "sizeBytes", file.getSize()
        );
    }

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listForEntity(String entityType, UUID entityId) {
        UUID workshopId = TenantContext.requireWorkshopId();
        return attachmentRepository.findByWorkshopIdAndEntityTypeAndEntityId(workshopId, entityType, entityId)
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

    /** Récupère le fichier stocké pour le servir au client (lecture statique). */
    public Path resolveForRead(UUID id) {
        UUID workshopId = TenantContext.requireWorkshopId();
        Attachment attachment = attachmentRepository.findById(id)
                .filter(a -> a.getWorkshopId().equals(workshopId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier introuvable"));
        Path path = Paths.get(attachment.getStoragePath()).toAbsolutePath().normalize();
        // Vérifie aussi les chemins réels pour bloquer les liens symboliques sortant du dossier.
        try {
            Path realRoot = uploadRoot.toRealPath();
            Path realPath = path.toRealPath();
            if (!realPath.startsWith(realRoot) || !Files.isRegularFile(realPath)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier introuvable");
            }
            return realPath;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Fichier introuvable");
        }
    }
}
