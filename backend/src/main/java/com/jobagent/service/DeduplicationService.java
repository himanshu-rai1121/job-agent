package com.jobagent.service;

import com.jobagent.dto.JobDTO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
@Slf4j
public class DeduplicationService {

    public List<JobDTO> deduplicate(List<JobDTO> jobs) {
        Map<String, JobDTO> seen = new LinkedHashMap<>();
        int dupes = 0;
        for (JobDTO job : jobs) {
            String key = normalizeUrl(job.getExternalUrl());
            if (key.isBlank()) {
                key = normalize(job.getTitle()) + "|" + normalize(job.getCompany());
            }
            if (!seen.containsKey(key)) {
                seen.put(key, job);
            } else {
                dupes++;
                // Keep the one with more info
                JobDTO existing = seen.get(key);
                if ((existing.getDescription() == null || existing.getDescription().isBlank())
                        && job.getDescription() != null && !job.getDescription().isBlank()) {
                    seen.put(key, job);
                }
            }
        }
        log.info("Deduplication: {} total → {} unique ({} duplicates removed)", jobs.size(), seen.size(), dupes);
        return new ArrayList<>(seen.values());
    }

    private String normalizeUrl(String url) {
        if (url == null || url.isBlank()) return "";
        url = url.toLowerCase().trim();
        url = url.replaceAll("\\?.*$", ""); // Remove query params
        url = url.replaceAll("#.*$", "");   // Remove fragments
        url = url.replaceAll("/$", "");     // Remove trailing slash
        return url;
    }

    private String normalize(String text) {
        if (text == null) return "";
        return text.toLowerCase().trim().replaceAll("[^a-z0-9]", "");
    }
}
