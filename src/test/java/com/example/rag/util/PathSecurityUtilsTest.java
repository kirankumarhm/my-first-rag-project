package com.example.rag.util;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.rag.exception.ValidationException;
import java.nio.file.Path;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PathSecurityUtilsTest {

    @TempDir
    Path tempDir;

    @Test
    @DisplayName("should strip directory segments and sanitize unsafe characters")
    void shouldSanitizeFilename_whenPathCharactersAreProvided() {
        String sanitized = PathSecurityUtils.sanitizeFilename("../../my handbook (final).pdf");

        assertThat(sanitized).isEqualTo("my_handbook__final_.pdf");
    }

    @Test
    @DisplayName("should reject non-PDF file extensions")
    void shouldRejectNonPdfFile_whenExtensionIsNotPdf() {
        assertThatThrownBy(() -> PathSecurityUtils.requirePdfExtension("notes.txt"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining(".pdf");
    }

    @Test
    @DisplayName("should block path traversal escaping allowed upload root")
    void shouldThrowValidationException_whenPathEscapesAllowedRoot() {
        assertThatThrownBy(() -> PathSecurityUtils.resolveInsideRoot(tempDir, "../escape.pdf"))
                .isInstanceOf(ValidationException.class)
                .hasMessageContaining("escapes");
    }

    @Test
    @DisplayName("should resolve valid path strictly inside allowed root")
    void shouldResolvePath_whenInsideAllowedRoot() throws Exception {
        Path resolved = PathSecurityUtils.resolveInsideRoot(tempDir, "safe.pdf");

        assertThat(resolved.getFileName().toString()).isEqualTo("safe.pdf");
        assertThat(resolved.startsWith(tempDir.toRealPath())).isTrue();
    }
}
