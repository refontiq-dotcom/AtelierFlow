package com.atelierflow.service;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Component
@ConditionalOnProperty(name = "atelierflow.storage.provider", havingValue = "cloudinary")
public class CloudinaryAttachmentStorage implements AttachmentStorage {
    private static final String PREFIX = "cloudinary:";
    private final Cloudinary cloudinary;

    public CloudinaryAttachmentStorage(
            @Value("${CLOUDINARY_CLOUD_NAME}") String cloudName,
            @Value("${CLOUDINARY_API_KEY}") String apiKey,
            @Value("${CLOUDINARY_API_SECRET}") String apiSecret) {
        this.cloudinary = new Cloudinary(ObjectUtils.asMap(
                "cloud_name", cloudName,
                "api_key", apiKey,
                "api_secret", apiSecret,
                "secure", true
        ));
    }

    @Override
    @SuppressWarnings("unchecked")
    public String store(byte[] content, UUID workshopId, UUID attachmentId, String extension) throws java.io.IOException {
        String publicId = "atelierflow/" + workshopId + "/" + attachmentId;
        try {
            Map<?, ?> uploaded = cloudinary.uploader().upload(content, ObjectUtils.asMap(
                    "resource_type", "image",
                    "type", "authenticated",
                    "public_id", publicId,
                    "overwrite", false,
                    "unique_filename", false,
                    "use_filename", false,
                    "context", "workshop_id=" + workshopId
            ));
            Object uploadedFormat = uploaded.get("format");
            String format = uploadedFormat instanceof String value && !value.isBlank()
                    ? value : extension.substring(1);
            return PREFIX + publicId + ":" + format;
        } catch (Exception e) {
            throw new java.io.IOException("Cloudinary upload failed", e);
        }
    }

    @Override
    public void delete(String storagePath) {
        AssetReference asset = parse(storagePath);
        try {
            cloudinary.uploader().destroy(asset.publicId(), ObjectUtils.asMap(
                    "resource_type", "image",
                    "type", "authenticated",
                    "invalidate", true
            ));
        } catch (Exception ignored) {
            // Best-effort cleanup. Do not leak provider errors or credentials.
        }
    }

    @Override
    public Optional<String> temporaryAccessUrl(String storagePath) {
        AssetReference asset = parse(storagePath);
        try {
            String url = cloudinary.privateDownload(
                    asset.publicId(),
                    asset.format(),
                    ObjectUtils.asMap(
                            "resource_type", "image",
                            "type", "authenticated",
                            "expires_at", (System.currentTimeMillis() / 1000L) + 300L
                    )
            );
            return Optional.of(url);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to create temporary attachment access", e);
        }
    }

    @Override
    public Path resolveLocalPath(String storagePath) {
        throw new UnsupportedOperationException("Cloudinary assets are not stored on the local filesystem");
    }

    private AssetReference parse(String storagePath) {
        if (storagePath == null || !storagePath.startsWith(PREFIX)) {
            throw new IllegalArgumentException("Invalid Cloudinary storage reference");
        }
        String value = storagePath.substring(PREFIX.length());
        int separator = value.lastIndexOf(':');
        if (separator <= 0 || separator == value.length() - 1) {
            throw new IllegalArgumentException("Invalid Cloudinary storage reference");
        }
        return new AssetReference(value.substring(0, separator), value.substring(separator + 1));
    }

    private record AssetReference(String publicId, String format) { }
}
