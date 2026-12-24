package com.courseqa.repository;

import com.courseqa.model.KnowledgeChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface KnowledgeChunkRepository extends JpaRepository<KnowledgeChunk, Long> {

    long countByDocumentId(Long documentId);

    @Modifying
    @Query("delete from KnowledgeChunk c where c.document.id = :documentId")
    int deleteAllByDocumentId(@Param("documentId") Long documentId);

    @Query("""
            select c
            from KnowledgeChunk c
            join fetch c.document d
            join fetch d.course course
            join fetch course.category
            join fetch course.instructor
            join fetch d.uploadedBy
            where c.id in :ids
            """)
    List<KnowledgeChunk> findAllWithSourcesByIds(@Param("ids") Collection<Long> ids);
}
