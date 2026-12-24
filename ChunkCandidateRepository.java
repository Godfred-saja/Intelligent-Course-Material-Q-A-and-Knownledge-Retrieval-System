package com.courseqa.repository;

import java.util.Collection;
import java.util.List;

/**
 * Database-backed candidate selection for retrieval. The full-text query is the
 * primary path; the LIKE fallback handles short terms and stopword-only queries
 * that MySQL's FULLTEXT index cannot match.
 */
public interface ChunkCandidateRepository {

    List<Long> findFullTextCandidateIds(String query, Long courseId, Long instructorId, int limit);

    List<Long> findLikeCandidateIds(Collection<String> tokens, Long courseId, Long instructorId, int limit);
}
