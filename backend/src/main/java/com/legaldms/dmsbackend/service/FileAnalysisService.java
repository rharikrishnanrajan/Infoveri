package com.legaldms.dmsbackend.service;

import org.apache.tika.metadata.Metadata;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Tika-based plaintext type detection and search-text extraction. Detection is
 * based on file content, not the client extension or content type.
 */
@Service
public class FileAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(FileAnalysisService.class);
    private static final int MAX_EXTRACTED_CHARS = 5_000_000;

    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "application/pdf", "application/pdf",
            "image/jpeg", "image/jpeg",
            "image/png", "image/png",
            "text/plain", "text/plain",
            "application/msword", "application/msword",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    /** Only PDF, DOCX and TXT are indexed by content; DOC is not. */
    private static final Set<String> EXTRACTABLE_TYPES = Set.of(
            "application/pdf",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            "text/plain"
    );

    public String detectAllowedMimeType(Path plaintextFile, String originalFileName) throws IOException {
        String rawDetected;
        if (Files.size(plaintextFile) == 0 && hasExtension(originalFileName, ".txt")) {
            // An empty text file has no magic bytes; only .txt is accepted in this case.
            rawDetected = "text/plain";
        } else {
            // Detect from the temp file path so container-based OLE2 detection
            // (DOC) can inspect the file, not just a generic stream's magic bytes.
            rawDetected = new org.apache.tika.Tika().detect(plaintextFile);
        }
        String baseType = normalizeMime(rawDetected);
        String allowed = ALLOWED_TYPES.get(baseType);
        if (allowed == null) {
            throw new UnsupportedFileTypeException("Unsupported file type");
        }
        return allowed;
    }

    public String extractText(Path plaintextFile, String mimeType) {
        if (mimeType == null || !EXTRACTABLE_TYPES.contains(mimeType)) {
            return null;
        }
        try (InputStream in = Files.newInputStream(plaintextFile)) {
            BodyContentHandler handler = new BodyContentHandler(MAX_EXTRACTED_CHARS);
            Metadata metadata = new Metadata();
            ParseContext context = new ParseContext();
            new AutoDetectParser().parse(in, handler, metadata, context);
            String text = handler.toString();
            if (text == null) {
                return null;
            }
            String stripped = text.strip();
            return stripped.isEmpty() ? null : stripped;
        } catch (Exception ex) {
            log.warn("Text extraction failed for mime type {}", mimeType);
            return null;
        }
    }

    private static String normalizeMime(String value) {
        if (value == null) {
            return "";
        }
        int semicolon = value.indexOf(';');
        String base = semicolon >= 0 ? value.substring(0, semicolon) : value;
        return base.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean hasExtension(String fileName, String extension) {
        return fileName != null && fileName.toLowerCase(Locale.ROOT).endsWith(extension);
    }
}
