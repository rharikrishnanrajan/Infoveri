package com.legaldms.dmsbackend.service;

import java.io.IOException;
import java.io.Writer;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

/** RFC 4180 CSV formatting for the streamed audit report. */
public final class AuditCsvWriter {

    public static final String HEADER =
            "id,occurred_at,user_id,user_email,action,entity_type,entity_id,case_id,document_id,"
                    + "ip_address,details,prev_hash,row_hash";

    private AuditCsvWriter() {
    }

    public static void writeHeader(Writer writer) throws IOException {
        writer.write(HEADER);
        writer.write("\r\n");
    }

    public static void writeRow(Writer writer, Row row) throws IOException {
        writer.write(formatRow(row));
        writer.write("\r\n");
    }

    static String formatRow(Row row) {
        StringBuilder line = new StringBuilder(256);
        appendField(line, row.id() != null ? row.id().toString() : null);
        appendField(line, row.occurredAt() != null
                ? DateTimeFormatter.ISO_INSTANT.format(row.occurredAt().toInstant())
                : null);
        appendField(line, text(row.userId()));
        appendField(line, row.userEmail());
        appendField(line, row.action());
        appendField(line, row.entityType());
        appendField(line, text(row.entityId()));
        appendField(line, text(row.caseId()));
        appendField(line, text(row.documentId()));
        appendField(line, row.ipAddress());
        appendField(line, row.details());
        appendField(line, row.prevHash());
        appendField(line, row.rowHash());
        return line.toString();
    }

    public static String escape(String value) {
        if (value == null) {
            return "";
        }
        boolean needsQuotes = value.indexOf(',') >= 0
                || value.indexOf('"') >= 0
                || value.indexOf('\r') >= 0
                || value.indexOf('\n') >= 0;
        if (!needsQuotes) {
            return value;
        }
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private static void appendField(StringBuilder line, String value) {
        if (line.length() > 0) {
            line.append(',');
        }
        line.append(escape(value));
    }

    private static String text(UUID id) {
        return id != null ? id.toString() : null;
    }

    public record Row(
            Long id,
            OffsetDateTime occurredAt,
            UUID userId,
            String userEmail,
            String action,
            String entityType,
            UUID entityId,
            UUID caseId,
            UUID documentId,
            String ipAddress,
            String details,
            String prevHash,
            String rowHash
    ) {
    }
}
