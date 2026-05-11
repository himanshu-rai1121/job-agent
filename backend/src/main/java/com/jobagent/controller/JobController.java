package com.jobagent.controller;

import com.jobagent.dto.JobDTO;
import com.jobagent.dto.StatsDTO;
import com.jobagent.entity.Job;
import com.jobagent.enums.JobSource;
import com.jobagent.enums.JobStatus;
import com.jobagent.repository.JobRepository;
import com.jobagent.service.JobScraperService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobRepository jobRepository;
    private final JobScraperService scraperService;

    @PostMapping("/search")
    public ResponseEntity<Map<String, Object>> triggerSearch() {
        Map<String, Object> result = scraperService.searchJobs();
        return ResponseEntity.ok(result);
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> listJobs(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String source,
            @RequestParam(required = false) Boolean remote,
            @RequestParam(required = false) String location,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {

        JobSource jobSource = null;
        if (source != null && !source.isBlank()) {
            try { jobSource = JobSource.valueOf(source.toUpperCase()); } catch (Exception ignored) {}
        }

        Page<Job> jobs = jobRepository.findActiveJobs(keyword, jobSource, remote, location, PageRequest.of(page, size));
        List<JobDTO> dtos = jobs.getContent().stream().map(this::toDTO).toList();

        Map<String, Object> response = new HashMap<>();
        response.put("jobs", dtos);
        response.put("totalElements", jobs.getTotalElements());
        response.put("totalPages", jobs.getTotalPages());
        response.put("currentPage", page);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobDTO> getJob(@PathVariable Long id) {
        return jobRepository.findById(id).map(j -> ResponseEntity.ok(toDTO(j)))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/save")
    public ResponseEntity<JobDTO> saveJob(@PathVariable Long id) {
        return updateStatus(id, JobStatus.SAVED);
    }

    @PutMapping("/{id}/hide")
    public ResponseEntity<JobDTO> hideJob(@PathVariable Long id) {
        return updateStatus(id, JobStatus.HIDDEN);
    }

    @PutMapping("/{id}/applied")
    public ResponseEntity<JobDTO> markApplied(@PathVariable Long id) {
        return updateStatus(id, JobStatus.APPLIED);
    }

    @PutMapping("/{id}/unsave")
    public ResponseEntity<JobDTO> unsaveJob(@PathVariable Long id) {
        return updateStatus(id, JobStatus.NEW);
    }

    @GetMapping("/applied")
    public ResponseEntity<Map<String, Object>> listApplied(
            @RequestParam(defaultValue = "0") int page, @RequestParam(defaultValue = "20") int size) {
        Page<Job> jobs = jobRepository.findByStatusOrderByUpdatedAtDesc(JobStatus.APPLIED, PageRequest.of(page, size));
        Map<String, Object> response = new HashMap<>();
        response.put("jobs", jobs.getContent().stream().map(this::toDTO).toList());
        response.put("totalElements", jobs.getTotalElements());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/stats")
    public ResponseEntity<StatsDTO> getStats() {
        long total = jobRepository.countByStatus(JobStatus.NEW) + jobRepository.countByStatus(JobStatus.SAVED);
        Map<String, Long> bySource = new HashMap<>();
        for (Object[] row : jobRepository.countBySourceGrouped()) {
            bySource.put(((JobSource) row[0]).getDisplayName(), (Long) row[1]);
        }
        return ResponseEntity.ok(StatsDTO.builder()
                .totalJobs(total)
                .savedJobs(jobRepository.countByStatus(JobStatus.SAVED))
                .appliedJobs(jobRepository.countByStatus(JobStatus.APPLIED))
                .newJobsToday(total)
                .jobsBySource(bySource)
                .build());
    }

    private ResponseEntity<JobDTO> updateStatus(Long id, JobStatus status) {
        return jobRepository.findById(id).map(job -> {
            job.setStatus(status);
            jobRepository.save(job);
            return ResponseEntity.ok(toDTO(job));
        }).orElse(ResponseEntity.notFound().build());
    }

    private JobDTO toDTO(Job j) {
        return JobDTO.builder().id(j.getId()).title(j.getTitle()).company(j.getCompany())
                .location(j.getLocation()).salary(j.getSalary()).externalUrl(j.getExternalUrl())
                .source(j.getSource()).description(j.getDescription()).tags(j.getTags())
                .isRemote(j.getIsRemote()).datePosted(j.getDatePosted()).status(j.getStatus())
                .companyLogo(j.getCompanyLogo()).createdAt(j.getCreatedAt()).build();
    }
}
