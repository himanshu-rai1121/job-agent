package com.jobagent.repository;

import com.jobagent.entity.SearchPreference;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SearchPreferenceRepository extends JpaRepository<SearchPreference, Long> {
}
