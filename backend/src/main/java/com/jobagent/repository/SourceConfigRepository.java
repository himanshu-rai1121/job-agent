package com.jobagent.repository;

import com.jobagent.entity.SourceConfig;
import com.jobagent.enums.JobSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SourceConfigRepository extends JpaRepository<SourceConfig, Long> {

    Optional<SourceConfig> findBySourceName(JobSource sourceName);

    List<SourceConfig> findByEnabledTrue();
}
