package com.courseqa.repository;

import com.courseqa.model.QueryResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface QueryResultRepository extends JpaRepository<QueryResult, Long> {

    List<QueryResult> findByQueryIdOrderByRankOrderAsc(Long queryId);

    long countByQueryId(Long queryId);
}
