package com.courseqa.repository;

import com.courseqa.model.QueryHistory;
import com.courseqa.model.QueryOutcome;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

public interface QueryHistoryRepository extends JpaRepository<QueryHistory, Long>,
        JpaSpecificationExecutor<QueryHistory> {

    Page<QueryHistory> findByStudentIdOrderByCreatedAtDesc(Long studentId, Pageable pageable);

    List<QueryHistory> findByCourseIdInAndCreatedAtAfterOrderByCreatedAtDesc(Collection<Long> courseIds,
                                                                            LocalDateTime after);

    List<QueryHistory> findTop5ByOrderByCreatedAtDesc();

    long countByStudentId(Long studentId);

    long countByStudentIdAndOutcome(Long studentId, QueryOutcome outcome);

    long countByOutcome(QueryOutcome outcome);

    long countByCreatedAtGreaterThanEqual(LocalDateTime since);

    long countByCourseIdIn(Collection<Long> courseIds);

    long countByCourseIdInAndOutcome(Collection<Long> courseIds, QueryOutcome outcome);

    @Query("select count(distinct q.question) from QueryHistory q where q.course.id in :courseIds")
    long countDistinctQuestionsByCourseIds(@Param("courseIds") Collection<Long> courseIds);

    @Query(value = """
            SELECT DATE(created_at) AS query_date, COUNT(*) AS total
            FROM query_history
            WHERE created_at >= :since
            GROUP BY DATE(created_at)
            ORDER BY query_date
            """, nativeQuery = true)
    List<Object[]> countQueriesByDaySince(@Param("since") LocalDateTime since);
}
