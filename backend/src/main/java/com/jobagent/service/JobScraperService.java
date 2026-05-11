package com.jobagent.service;

import com.jobagent.dto.JobDTO;
import com.jobagent.entity.Job;
import com.jobagent.entity.SearchPreference;
import com.jobagent.entity.SourceConfig;
import com.jobagent.enums.JobStatus;
import com.jobagent.repository.JobRepository;
import com.jobagent.repository.SearchPreferenceRepository;
import com.jobagent.repository.SourceConfigRepository;
import com.jobagent.service.sources.JobSourceStrategy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class JobScraperService {

    private final List<JobSourceStrategy> sources;
    private final JobRepository jobRepository;
    private final SourceConfigRepository sourceConfigRepository;
    private final SearchPreferenceRepository searchPreferenceRepository;
    private final DeduplicationService deduplicationService;

    /** Manual trigger from API */
    public Map<String, Object> searchJobs() {
        log.info("Starting job search across enabled sources...");
        SearchPreference prefs = searchPreferenceRepository.findAll().stream()
                .findFirst().orElse(SearchPreference.builder().keywords("Software Developer").build());
        List<SourceConfig> enabledConfigs = sourceConfigRepository.findByEnabledTrue();
        Set<String> enabledNames = new HashSet<>();
        for (SourceConfig sc : enabledConfigs) enabledNames.add(sc.getSourceName().name());

        List<JobSourceStrategy> activeSources = sources.stream()
                .filter(s -> enabledNames.contains(s.getSourceName().name()))
                .toList();

        log.info("Active sources: {}", activeSources.stream().map(s -> s.getSourceName().name()).toList());

        // Run sources concurrently
        ExecutorService executor = Executors.newFixedThreadPool(Math.min(activeSources.size(), 4));
        List<Future<List<JobDTO>>> futures = new ArrayList<>();
        for (JobSourceStrategy source : activeSources) {
            futures.add(executor.submit(() -> {
                try { return source.fetchJobs(prefs); }
                catch (Exception e) { log.error("Source {} failed: {}", source.getSourceName(), e.getMessage()); return List.of(); }
            }));
        }

        List<JobDTO> allJobs = new ArrayList<>();
        for (Future<List<JobDTO>> f : futures) {
            try { allJobs.addAll(f.get(60, TimeUnit.SECONDS)); }
            catch (Exception e) { log.error("Source fetch timeout: {}", e.getMessage()); }
        }
        executor.shutdown();

        // Deduplicate
        List<JobDTO> unique = deduplicationService.deduplicate(allJobs);
        int newCount = 0, skippedCount = 0, updatedCount = 0;

        for (JobDTO dto : unique) {
            if (dto.getExternalUrl() == null || dto.getExternalUrl().isBlank()) continue;
            Optional<Job> existing = jobRepository.findByExternalUrl(dto.getExternalUrl());
            if (existing.isPresent()) {
                Job job = existing.get();
                if (job.getStatus() == JobStatus.APPLIED || job.getStatus() == JobStatus.HIDDEN) {
                    skippedCount++;
                    continue;
                }
                // Update metadata for NEW/SAVED jobs
                if (dto.getDescription() != null && !dto.getDescription().isBlank()) job.setDescription(dto.getDescription());
                if (dto.getSalary() != null && !dto.getSalary().isBlank()) job.setSalary(dto.getSalary());
                jobRepository.save(job);
                updatedCount++;
            } else {
                Job job = Job.builder().title(dto.getTitle()).company(dto.getCompany())
                        .location(dto.getLocation()).salary(dto.getSalary()).externalUrl(dto.getExternalUrl())
                        .source(dto.getSource()).description(dto.getDescription()).tags(dto.getTags())
                        .isRemote(dto.getIsRemote() != null ? dto.getIsRemote() : false)
                        .datePosted(dto.getDatePosted()).status(JobStatus.NEW)
                        .companyLogo(dto.getCompanyLogo()).build();
                jobRepository.save(job);
                newCount++;
            }
        }

        // Update lastScrapedAt for active sources
        for (SourceConfig sc : enabledConfigs) {
            sc.setLastScrapedAt(LocalDateTime.now());
            sourceConfigRepository.save(sc);
        }

        Map<String, Object> result = new HashMap<>();
        result.put("totalFetched", allJobs.size());
        result.put("uniqueAfterDedup", unique.size());
        result.put("newJobs", newCount);
        result.put("updatedJobs", updatedCount);
        result.put("skippedApplied", skippedCount);
        result.put("sourcesUsed", activeSources.stream().map(s -> s.getSourceName().getDisplayName()).toList());
        log.info("Search complete: {} new, {} updated, {} skipped (applied/hidden)", newCount, updatedCount, skippedCount);
        return result;
    }

    /** Scheduled auto-search every 30 minutes */
    @Scheduled(fixedDelayString = "${scraper.interval-minutes:30}000", initialDelay = 60000)
    public void scheduledSearch() {
        log.info("Running scheduled job search...");
        searchJobs();
    }
}
