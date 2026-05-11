package com.jobagent.repository;

import com.jobagent.entity.Job;
import com.jobagent.enums.JobSource;
import com.jobagent.enums.JobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface JobRepository extends JpaRepository<Job, Long> {

    Optional<Job> findByExternalUrl(String externalUrl);

    boolean existsByExternalUrl(String externalUrl);

    /** List jobs excluding APPLIED and HIDDEN, with optional filters */
    @Query("SELECT j FROM Job j WHERE j.status NOT IN ('APPLIED', 'HIDDEN') " +
           "AND (:keyword IS NULL OR LOWER(j.title) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "    OR LOWER(j.company) LIKE LOWER(CONCAT('%', :keyword, '%')) " +
           "    OR LOWER(j.tags) LIKE LOWER(CONCAT('%', :keyword, '%'))) " +
           "AND (:source IS NULL OR j.source = :source) " +
           "AND (:remote IS NULL OR j.isRemote = :remote) " +
           "AND (:location IS NULL OR LOWER(j.location) LIKE LOWER(CONCAT('%', :location, '%'))) " +
           "ORDER BY j.createdAt DESC")
    Page<Job> findActiveJobs(
            @Param("keyword") String keyword,
            @Param("source") JobSource source,
            @Param("remote") Boolean remote,
            @Param("location") String location,
            Pageable pageable
    );

    /** List applied jobs */
    Page<Job> findByStatusOrderByUpdatedAtDesc(JobStatus status, Pageable pageable);

    /** Count by status */
    long countByStatus(JobStatus status);

    /** Count by source */
    long countBySource(JobSource source);

    /** Recent jobs for dashboard */
    List<Job> findTop10ByStatusNotInOrderByCreatedAtDesc(List<JobStatus> statuses);

    /** Stats: count per source */
    @Query("SELECT j.source, COUNT(j) FROM Job j WHERE j.status NOT IN ('APPLIED', 'HIDDEN') GROUP BY j.source")
    List<Object[]> countBySourceGrouped();
}
