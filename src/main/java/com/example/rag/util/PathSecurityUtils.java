package com.example.rag.util;

import com.example.rag.exception.ValidationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Stateless security utilities for canonicalizing file paths, enforcing directory
 * allow-lists, preventing symlink/path traversal attacks, and sanitizing filenames.
 */
public final class PathSecurityUtils {

    private static final Pattern SAFE_FILENAME_PATTERN = Pattern.compile("[^a-zA-Z0-9._-]");

    private PathSecurityUtils() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    /**
     * Sanitizes an untrusted uploaded filename by stripping directory components
     * and replacing unsafe characters with underscores.
     *
     * @param rawFilename raw filename from multipart upload or user request
     * @return sanitized base filename
     * @throws ValidationException if the filename is null, blank, or invalid
     */
    public static String sanitizeFilename(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new ValidationException("Document filename must not be empty");
        }
        String baseName = Path.of(rawFilename).getFileName().toString().trim();
        String sanitized = SAFE_FILENAME_PATTERN.matcher(baseName).replaceAll("_");
        if (sanitized.isBlank() || sanitized.equals(".") || sanitized.equals("..")) {
            throw new ValidationException("Invalid document filename: " + rawFilename);
        }
        return sanitized;
    }

    /**
     * Ensures the given filename carries a PDF extension (case-insensitive).
     *
     * @param filename sanitized filename
     * @throws ValidationException if the file does not end with {@code .pdf}
     */
    public static void requirePdfExtension(String filename) {
        if (filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(RagConstants.PDF_EXTENSION)) {
            throw new ValidationException("Only PDF documents (.pdf) are supported for ingestion");
        }
    }

    /**
     * Resolves a target path beneath an allowed root directory, canonicalizing both
     * paths and resolving symlinks when the target already exists to block traversal escapes.
     *
     * @param allowedRoot configured root directory
     * @param relativeName untrusted relative file name or path
     * @return canonicalized path strictly contained within {@code allowedRoot}
     * @throws ValidationException if the path escapes the allowed root or cannot be resolved
     */
    public static Path resolveInsideRoot(Path allowedRoot, String relativeName) {
        try {
            Files.createDirectories(allowedRoot);
            Path canonicalRoot = allowedRoot.toRealPath();
            Path normalizedTarget = canonicalRoot.resolve(relativeName).normalize();
            Path canonicalTarget = Files.exists(normalizedTarget)
                    ? normalizedTarget.toRealPath()
                    : normalizedTarget;

            if (!canonicalTarget.startsWith(canonicalRoot)) {
                throw new ValidationException("Resolved path escapes the allowed root directory");
            }
            return canonicalTarget;
        } catch (IOException ex) {
            throw new ValidationException("Unable to safely resolve document path: " + ex.getMessage(), ex);
        }
    }
}
