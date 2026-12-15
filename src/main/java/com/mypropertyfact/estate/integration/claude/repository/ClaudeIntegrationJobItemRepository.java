package com.mypropertyfact.estate.integration.claude.repository;

import com.mypropertyfact.estate.integration.claude.entity.ClaudeIntegrationJobItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface ClaudeIntegrationJobItemRepository extends JpaRepository<ClaudeIntegrationJobItem, Long> {

    List<ClaudeIntegrationJobItem> findByJob_IdOrderByExcelRowAsc(Long jobRefId);

    /** Which of the given project ids were created by a Claude import. */
    @Query("SELECT DISTINCT i.projectId FROM ClaudeIntegrationJobItem i WHERE i.projectId IN :projectIds")
    List<Integer> findAutomationProjectIds(@Param("projectIds") Collection<Integer> projectIds);

    /** Claude-imported projects that still exist, optionally only those live on the website. */
    @Query("""
            SELECT COUNT(p) FROM Project p
            WHERE (:publishedOnly = false OR p.status = true)
              AND p.id IN (SELECT i.projectId FROM ClaudeIntegrationJobItem i WHERE i.projectId IS NOT NULL)
            """)
    long countAutomationProjects(@Param("publishedOnly") boolean publishedOnly);
}
