package com.legaldms.dmsbackend.repository;

import com.legaldms.dmsbackend.domain.enums.ClassificationLevel;
import com.legaldms.dmsbackend.domain.enums.DocumentType;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ranked full-text document search on PostgreSQL. The generated
 * documents.search_vector column is read-only and never mapped for writes.
 */
@Repository
public class SearchQueryRepository {

    private static final String COLUMNS = """
            SELECT d.id,
                   d.title,
                   CAST(d.doc_type AS TEXT) AS doc_type,
                   CAST(d.classification AS TEXT) AS classification,
                   d.tags,
                   d.case_id,
                   c.case_number,
                   ts_headline(
                       'english',
                       CASE
                           WHEN CAST(d.classification AS TEXT) = 'SECRET' THEN d.title
                           ELSE COALESCE(d.extracted_text, d.title)
                       END,
                       search_query.q,
                       'StartSel=<mark>, StopSel=</mark>, MaxWords=35, MinWords=15, MaxFragments=2'
                   ) AS snippet,
                   ts_rank_cd(d.search_vector, search_query.q) AS relevance,
                   d.created_at
            FROM documents d
            JOIN cases c ON c.id = d.case_id
            CROSS JOIN LATERAL (SELECT websearch_to_tsquery('english', :q) AS q) search_query
            """;

    private static final String COUNT_SELECT = """
            SELECT COUNT(*)
            FROM documents d
            CROSS JOIN LATERAL (SELECT websearch_to_tsquery('english', :q) AS q) search_query
            """;

    private final NamedParameterJdbcTemplate jdbcTemplate;

    public SearchQueryRepository(NamedParameterJdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public SearchPage search(SearchQuery query, int limit, long offset) {
        FilterClause filter = buildFilter(query);

        MapSqlParameterSource countParams = new MapSqlParameterSource(filter.params());
        Long totalValue = jdbcTemplate.queryForObject(COUNT_SELECT + filter.where(), countParams, Long.class);
        long total = totalValue != null ? totalValue : 0L;

        if (total == 0 || limit <= 0 || offset >= total) {
            return new SearchPage(List.of(), total);
        }

        MapSqlParameterSource dataParams = new MapSqlParameterSource(filter.params());
        dataParams.addValue("limit", limit);
        dataParams.addValue("offset", offset);
        String sql = COLUMNS + filter.where()
                + " ORDER BY relevance DESC, d.created_at DESC, d.id ASC LIMIT :limit OFFSET :offset";

        List<SearchHit> hits = jdbcTemplate.query(sql, dataParams, (rs, rowNum) -> new SearchHit(
                JdbcRowSupport.readUuid(rs, "id"),
                rs.getString("title"),
                DocumentType.valueOf(rs.getString("doc_type")),
                ClassificationLevel.valueOf(rs.getString("classification")),
                JdbcRowSupport.readStringArray(rs, "tags"),
                JdbcRowSupport.readUuid(rs, "case_id"),
                rs.getString("case_number"),
                rs.getString("snippet"),
                rs.getDouble("relevance"),
                JdbcRowSupport.readOffsetDateTime(rs, "created_at")
        ));
        return new SearchPage(hits, total);
    }

    private FilterClause buildFilter(SearchQuery query) {
        StringBuilder where = new StringBuilder(" WHERE d.search_vector @@ search_query.q");
        Map<String, Object> params = new LinkedHashMap<>();
        params.put("q", query.text());

        if (query.caseId() != null) {
            where.append(" AND d.case_id = :caseId");
            params.put("caseId", query.caseId());
        }
        if (query.type() != null) {
            where.append(" AND CAST(d.doc_type AS TEXT) = :docType");
            params.put("docType", query.type().name());
        }
        if (query.classification() != null) {
            where.append(" AND CAST(d.classification AS TEXT) = :classification");
            params.put("classification", query.classification().name());
        }
        if (query.from() != null) {
            where.append(" AND d.created_at >= :from");
            params.put("from", query.from());
        }
        if (query.to() != null) {
            where.append(" AND d.created_at <= :to");
            params.put("to", query.to());
        }
        if (query.userId() != null) {
            where.append(" AND ").append(DocumentAccessSql.accessibleDocumentPredicate("d"));
            params.put("userId", query.userId());
            params.put("now", query.now());
        }
        return new FilterClause(where.toString(), params);
    }

    private record FilterClause(String where, Map<String, Object> params) {
    }

    public record SearchQuery(
            String text,
            UUID caseId,
            DocumentType type,
            ClassificationLevel classification,
            OffsetDateTime from,
            OffsetDateTime to,
            UUID userId,
            OffsetDateTime now
    ) {
    }

    public record SearchHit(
            UUID id,
            String title,
            DocumentType docType,
            ClassificationLevel classification,
            List<String> tags,
            UUID caseId,
            String caseNumber,
            String snippet,
            double rank,
            OffsetDateTime createdAt
    ) {
    }

    public record SearchPage(List<SearchHit> hits, long totalElements) {
    }
}
