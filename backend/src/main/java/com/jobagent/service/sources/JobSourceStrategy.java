package com.jobagent.service.sources;

import com.jobagent.dto.JobDTO;
import com.jobagent.entity.SearchPreference;
import com.jobagent.enums.JobSource;

import java.util.List;

/**
 * Strategy interface for all job sources.
 * Each source implements this to provide a unified scraping interface.
 */
public interface JobSourceStrategy {

    /** Which source this strategy handles */
    JobSource getSourceName();

    /** Fetch jobs based on user's search preferences */
    List<JobDTO> fetchJobs(SearchPreference prefs);

    /** Whether this source requires an API key to function */
    boolean requiresApiKey();
}
