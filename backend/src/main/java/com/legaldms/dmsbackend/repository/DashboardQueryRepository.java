package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.enums.ApprovalStatus;
import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import com.legaldms.dmsbackend.web.dto.DashboardActivityResponse;
import com.legaldms.dmsbackend.web.dto.DocumentSummaryResponse;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

/** Read-side aggregation queries backing the caller-scoped dashboard. */
@Repository
public class DashboardQueryRepository {

    private static final String UUID_TEXT_REGEX =
            "'^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$'";

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public DashboardQueryRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public long countActiveCases(AccessScope scope) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM cases c WHERE CAST(c.status AS TEXT) <> 'CLOSED'");
        if (!scope.isGlobal()) {
            sql.append("""
                     AND (
                         c.lead_officer_id = :userId
                         OR EXISTS (
                             SELECT 1 FROM case_members cm
                             WHERE cm.case_id = c.id AND cm.user_id = :userId
                         )
                     )
                    """);
            addScope(params, scope);
        }
        Long count = jdbcTemplate.queryForObject(sql.toString(), params, Long.class);
        return count != null ? count : 0L;
    }

    public long countDocuments(AccessScope scope) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM documents d");
        if (!scope.isGlobal()) {
            sql.append(" WHERE ").append(DocumentAccessSql.accessibleDocumentPredicate("d"));
            addScope(params, scope);
        }
        Long count = jdbcTemplate.queryForObject(sql.toString(), params, Long.class);
        return count != null ? count : 0L;
    }

    public List<DocumentSummaryResponse> recentDocuments(AccessScope scope, int limit) {
        MapSqlParameterSource params = new MapSqlParameterSource("limit", limit);
        StringBuilder sql = new StringBuilder("""
                SELECT d.id,
                       CAST(d.doc_type AS TEXT) AS doc_type,
                       d.title,
                       CAST(d.classification AS TEXT) AS classification,
                       d.tags,
                       CAST(d.approval_status AS TEXT) AS approval_status,
                       d.current_version_id,
                       v.version_no,
                       v.sha256,
                       d.created_at,
                       d.updated_at
                FROM documents d
                LEFT JOIN document_versions v ON v.id = d.current_version_id
                """);
        if (!scope.isGlobal()) {
            sql.append(" WHERE ").append(DocumentAccessSql.accessibleDocumentPredicate("d"));
            addScope(params, scope);
        }
        sql.append(" ORDER BY d.updated_at DESC, d.created_at DESC, d.id ASC LIMIT :limit");
        return jdbcTemplate.query(sql.toString(), params, (rs, rowNum) -> new DocumentSummaryResponse(
                JdbcRowSupport.readUuid(rs, "id"),
                DocumentType.valueOf(rs.getString("doc_type")),
                rs.getString("title"),
                ClassificationLevel.valueOf(rs.getString("classification")),
                JdbcRowSupport.readStringArray(rs, "tags"),
                ApprovalStatus.valueOf(rs.getString("approval_status")),
                JdbcRowSupport.readUuid(rs, "current_version_id"),
                JdbcRowSupport.readInteger(rs, "version_no"),
                rs.getString("sha256"),
                JdbcRowSupport.readOffsetDateTime(rs, "created_at"),
                JdbcRowSupport.readOffsetDateTime(rs, "updated_at")
        ));
    }

    public List<DashboardActivityResponse> recentActivity(AccessScope scope, int limit) {
        MapSqlParameterSource params = new MapSqlParameterSource("limit", limit);
        if (scope.isGlobal()) {
            String sql = """
                    SELECT a.id,
                           a.occurred_at,
                           a.user_id,
                           a.user_email,
                           u.full_name AS user_full_name,
                           a.action,
                           a.entity_type,
                           a.entity_id,
                           a.case_id,
                           doc.id AS document_id,
                           doc.title AS document_title,
                           a.details::text AS details_json
                    FROM audit_log a
                    LEFT JOIN users u ON u.id = a.user_id
                    LEFT JOIN documents doc ON doc.id = CASE
                        WHEN a.entity_type = 'DOCUMENT' THEN a.entity_id
                        WHEN a.details ->> 'documentId' ~* %s
                            THEN CAST(a.details ->> 'documentId' AS uuid)
                        ELSE NULL
                    END
                    ORDER BY a.occurred_at DESC, a.id DESC
                    LIMIT :limit
                    """.formatted(UUID_TEXT_REGEX);
            return jdbcTemplate.query(sql, params, this::mapActivity);
        }

        addScope(params, scope);
        String sql = ("""
                WITH accessible_cases AS (
                    SELECT c.id
                    FROM cases c
                    WHERE c.lead_officer_id = :userId
                       OR EXISTS (
                           SELECT 1 FROM case_members cm
                           WHERE cm.case_id = c.id AND cm.user_id = :userId
                       )
                ),
                accessible_docs AS (
                    SELECT d.id, d.title
                    FROM documents d
                    WHERE %s
                )
                SELECT a.id,
                       a.occurred_at,
                       a.user_id,
                       a.user_email,
                       u.full_name AS user_full_name,
                       a.action,
                       a.entity_type,
                       a.entity_id,
                       a.case_id,
                       ad.id AS document_id,
                       ad.title AS document_title,
                       a.details::text AS details_json
                FROM audit_log a
                LEFT JOIN users u ON u.id = a.user_id
                LEFT JOIN accessible_docs ad ON ad.id = CASE
                    WHEN a.entity_type = 'DOCUMENT' THEN a.entity_id
                    WHEN a.details ->> 'documentId' ~* %s
                        THEN CAST(a.details ->> 'documentId' AS uuid)
                    ELSE NULL
                END
                WHERE a.user_id = :userId
                   OR (a.entity_type = 'CASE' AND a.entity_id IN (SELECT id FROM accessible_cases))
                   OR ad.id IS NOT NULL
                ORDER BY a.occurred_at DESC, a.id DESC
                LIMIT :limit
                """).formatted(DocumentAccessSql.accessibleDocumentPredicate("d"), UUID_TEXT_REGEX);
        return jdbcTemplate.query(sql, params, this::mapActivity);
    }

    public String integrityStatus(AccessScope scope) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        String accessibleFilter = "";
        if (!scope.isGlobal()) {
            accessibleFilter = " AND e.doc_id IN (SELECT d.id FROM documents d WHERE "
                    + DocumentAccessSql.accessibleDocumentPredicate("d") + ")";
            addScope(params, scope);
        }
        String sql = ("""
                SELECT COUNT(*) AS total,
                       COUNT(*) FILTER (WHERE latest.passed) AS passed
                FROM (
                    SELECT DISTINCT ON (e.doc_id) e.doc_id, e.passed
                    FROM (
                        SELECT a.id,
                               a.occurred_at,
                               (a.action = 'INTEGRITY_CHECK_PASSED') AS passed,
                               CASE
                                   WHEN a.entity_type = 'DOCUMENT' THEN a.entity_id
                                   WHEN a.details ->> 'documentId' ~* %s
                                       THEN CAST(a.details ->> 'documentId' AS uuid)
                                   ELSE NULL
                               END AS doc_id
                        FROM audit_log a
                        WHERE a.action IN ('INTEGRITY_CHECK_PASSED', 'INTEGRITY_CHECK_FAILED', 'DECRYPTION_FAILED')
                    ) e
                    WHERE e.doc_id IS NOT NULL%s
                    ORDER BY e.doc_id, e.occurred_at DESC, e.id DESC
                ) latest
                """).formatted(UUID_TEXT_REGEX, accessibleFilter);
        long[] counts = jdbcTemplate.queryForObject(sql, params, (rs, rowNum) ->
                new long[]{rs.getLong("total"), rs.getLong("passed")});
        long total = counts != null ? counts[0] : 0L;
        long passed = counts != null ? counts[1] : 0L;
        return determineIntegrityStatus(total, passed);
    }

    static String determineIntegrityStatus(long total, long passed) {
        if (total <= 0) {
            return "UNVERIFIED";
        }
        if (passed >= total) {
            return "VERIFIED";
        }
        if (passed <= 0) {
            return "FAILED";
        }
        return "PARTIAL";
    }

    private DashboardActivityResponse mapActivity(java.sql.ResultSet rs, int rowNum) throws java.sql.SQLException {
        return new DashboardActivityResponse(
                rs.getLong("id"),
                JdbcRowSupport.readOffsetDateTime(rs, "occurred_at"),
                JdbcRowSupport.readUuid(rs, "user_id"),
                rs.getString("user_email"),
                rs.getString("user_full_name"),
                rs.getString("action"),
                rs.getString("entity_type"),
                JdbcRowSupport.readUuid(rs, "entity_id"),
                JdbcRowSupport.readUuid(rs, "case_id"),
                JdbcRowSupport.readUuid(rs, "document_id"),
                rs.getString("document_title"),
                JdbcRowSupport.parseJsonMap(rs.getString("details_json"))
        );
    }

    private void addScope(MapSqlParameterSource params, AccessScope scope) {
        params.addValue("userId", scope.userId());
        params.addValue("now", scope.now());
    }
}
