package com.courseqa.repository;

import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

@Repository
public class ChunkCandidateRepositoryImpl implements ChunkCandidateRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public ChunkCandidateRepositoryImpl(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<Long> findFullTextCandidateIds(String query, Long courseId, Long instructorId, int limit) {
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("query", query)
                .addValue("courseId", courseId)
                .addValue("instructorId", instructorId)
                .addValue("limit", limit);

        String sql = """
                SELECT kc.id
                FROM knowledge_chunks kc
                JOIN course_documents d ON d.id = kc.document_id
                JOIN courses c ON c.id = d.course_id
                WHERE d.active = TRUE
                  AND d.processing_status = 'PROCESSED'
                  AND (:courseId IS NULL OR d.course_id = :courseId)
                  AND (:instructorId IS NULL OR c.instructor_id = :instructorId)
                  AND MATCH(kc.content) AGAINST (:query IN NATURAL LANGUAGE MODE) > 0
                ORDER BY MATCH(kc.content) AGAINST (:query IN NATURAL LANGUAGE MODE) DESC, kc.id ASC
                LIMIT :limit
                """;
        return jdbc.queryForList(sql, params, Long.class);
    }

    @Override
    public List<Long> findLikeCandidateIds(Collection<String> tokens, Long courseId, Long instructorId, int limit) {
        if (tokens == null || tokens.isEmpty()) {
            return List.of();
        }
        List<String> clauses = new ArrayList<>();
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("courseId", courseId)
                .addValue("instructorId", instructorId)
                .addValue("limit", limit);

        int index = 0;
        for (String token : tokens) {
            clauses.add("LOWER(kc.content) LIKE :token" + index);
            params.addValue("token" + index, "%" + token.toLowerCase() + "%");
            index++;
        }

        String sql = "SELECT kc.id FROM knowledge_chunks kc "
                + "JOIN course_documents d ON d.id = kc.document_id "
                + "JOIN courses c ON c.id = d.course_id "
                + "WHERE d.active = TRUE AND d.processing_status = 'PROCESSED' "
                + "AND (:courseId IS NULL OR d.course_id = :courseId) "
                + "AND (:instructorId IS NULL OR c.instructor_id = :instructorId) "
                + "AND (" + String.join(" OR ", clauses) + ") "
                + "ORDER BY kc.id ASC LIMIT :limit";
        return jdbc.queryForList(sql, params, Long.class);
    }
}
