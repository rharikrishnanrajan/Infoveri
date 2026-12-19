package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.service.AuditCsvWriter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.io.Writer;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Streams audit rows straight from a forward-only PostgreSQL cursor into CSV,
 * so a report never has to materialize the whole log in memory.
 */
@Repository
public class AuditCsvRepository {

    private static final int FETCH_SIZE = 500;

    private static final String BASE_SELECT = """
            SELECT a.id,
                   a.occurred_at,
                   a.user_id,
                   a.user_email,
                   a.action,
                   a.entity_type,
                   a.entity_id,
                   a.case_id,
                   CASE
                       WHEN a.entity_type = 'DOCUMENT' THEN a.entity_id
                       WHEN a.details ->> 'documentId' ~* '^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$'
                           THEN CAST(a.details ->> 'documentId' AS uuid)
                       ELSE NULL
                   END AS document_id,
                   a.ip_address,
                   a.details::text AS details,
                   a.prev_hash,
                   a.row_hash
            FROM audit_log a
            """;

    private final JdbcTemplate jdbcTemplate;

    public AuditCsvRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Runs in a read-only transaction so the connection is not in auto-commit
     * mode; PostgreSQL's JDBC driver only honours fetchSize and streams rows
     * incrementally when auto-commit is off.
     */
    @Transactional(readOnly = true)
    public void streamCsv(OffsetDateTime from, OffsetDateTime to, Writer writer) throws IOException {
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        List<Object> args = new ArrayList<>();
        StringBuilder filters = new StringBuilder();
        if (from != null) {
            filters.append(" AND a.occurred_at >= ?");
            args.add(from);
        }
        if (to != null) {
            filters.append(" AND a.occurred_at <= ?");
            args.add(to);
        }
        if (!filters.isEmpty()) {
            sql.append(" WHERE 1 = 1").append(filters);
        }
        sql.append(" ORDER BY a.occurred_at ASC, a.id ASC");

        Writer out = writer instanceof BufferedWriter ? writer : new BufferedWriter(writer);
        try {
            AuditCsvWriter.writeHeader(out);
            jdbcTemplate.query(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        sql.toString(), ResultSet.TYPE_FORWARD_ONLY, ResultSet.CONCUR_READ_ONLY);
                ps.setFetchSize(FETCH_SIZE);
                int index = 1;
                for (Object arg : args) {
                    ps.setObject(index++, arg);
                }
                return ps;
            }, rs -> {
                try {
                    AuditCsvWriter.writeRow(out, new AuditCsvWriter.Row(
                            rs.getLong("id"),
                            JdbcRowSupport.readOffsetDateTime(rs, "occurred_at"),
                            JdbcRowSupport.readUuid(rs, "user_id"),
                            rs.getString("user_email"),
                            rs.getString("action"),
                            rs.getString("entity_type"),
                            JdbcRowSupport.readUuid(rs, "entity_id"),
                            JdbcRowSupport.readUuid(rs, "case_id"),
                            JdbcRowSupport.readUuid(rs, "document_id"),
                            rs.getString("ip_address"),
                            rs.getString("details"),
                            rs.getString("prev_hash"),
                            rs.getString("row_hash")
                    ));
                } catch (IOException ex) {
                    throw new UncheckedIOException(ex);
                }
            });
            out.flush();
        } catch (UncheckedIOException ex) {
            throw ex.getCause();
        }
    }
}
