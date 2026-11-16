package com.tecnoweb.correo.modules.tickets.services;

import com.tecnoweb.correo.shared.infra.email.IncomingAttachment;
import io.github.cdimascio.dotenv.Dotenv;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.UUID;

/**
 * Stores incoming ticket email attachments as {@code <uuid>.<ext>} inside {@code PATH_DIR}.
 */
public class TicketAttachmentStorageService {

    private static final int MAX_ORIGINAL_NAME_LENGTH = 255;
    private static final int MAX_EXTENSION_LENGTH = 20;

    private final Path baseDirectory;

    public TicketAttachmentStorageService() {
        this(resolveConfiguredPathDir());
    }

    public TicketAttachmentStorageService(Path baseDirectory) {
        this.baseDirectory = baseDirectory;
    }

    public StoredAttachmentResult store(IncomingAttachment attachment) {
        if (attachment == null) {
            throw new IllegalArgumentException("Attachment cannot be null.");
        }
        if (baseDirectory == null) {
            throw new IllegalStateException("PATH_DIR is not configured in .env or environment variables.");
        }

        String originalName = sanitizeOriginalName(attachment.originalName());
        String extension = sanitizeExtension(attachment.extension(), originalName);
        String storedName = UUID.randomUUID() + "." + extension;
        Path targetPath = baseDirectory.resolve(storedName).toAbsolutePath().normalize();

        try {
            Files.createDirectories(baseDirectory);
            Files.write(targetPath, attachment.content());
        } catch (IOException ex) {
            throw new IllegalStateException(
                    "Failed to store attachment '" + originalName + "' in " + baseDirectory + ": " + ex.getMessage(),
                    ex);
        }

        return new StoredAttachmentResult(originalName, extension, storedName, targetPath.toString());
    }

    private static Path resolveConfiguredPathDir() {
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
        String configured = dotenv.get("PATH_DIR");
        if (configured == null || configured.isBlank()) {
            configured = System.getenv("PATH_DIR");
        }
        if (configured == null || configured.isBlank()) {
            return null;
        }
        return Paths.get(configured.trim());
    }

    private static String sanitizeOriginalName(String rawName) {
        if (rawName == null || rawName.isBlank()) {
            return "attachment.bin";
        }
        String fileNameOnly = Paths.get(rawName.trim()).getFileName().toString();
        if (fileNameOnly.length() > MAX_ORIGINAL_NAME_LENGTH) {
            return fileNameOnly.substring(0, MAX_ORIGINAL_NAME_LENGTH);
        }
        return fileNameOnly;
    }

    private static String sanitizeExtension(String rawExtension, String originalName) {
        String candidate = rawExtension;
        if (candidate == null || candidate.isBlank()) {
            int dotIndex = originalName.lastIndexOf('.');
            if (dotIndex >= 0 && dotIndex < originalName.length() - 1) {
                candidate = originalName.substring(dotIndex + 1);
            }
        }
        if (candidate == null) {
            return "bin";
        }
        String cleaned = candidate.replace(".", "")
                .replaceAll("[^a-zA-Z0-9_-]", "")
                .toLowerCase(Locale.ROOT);
        if (cleaned.isEmpty()) {
            return "bin";
        }
        if (cleaned.length() > MAX_EXTENSION_LENGTH) {
            return cleaned.substring(0, MAX_EXTENSION_LENGTH);
        }
        return cleaned;
    }

    public record StoredAttachmentResult(
            String originalName,
            String extension,
            String storedName,
            String storedPath
    ) {
    }
}
