package com.jobagent.controller;

import com.jobagent.dto.CoverLetterResponse;
import com.jobagent.entity.Job;
import com.jobagent.repository.JobRepository;
import com.jobagent.service.CoverLetterService;
import com.jobagent.service.ResumeTailorService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/prep")
@RequiredArgsConstructor
public class PrepController {

    private final JobRepository jobRepository;
    private final ResumeTailorService resumeTailorService;
    private final CoverLetterService coverLetterService;

    @PostMapping("/{jobId}/resume")
    public ResponseEntity<byte[]> tailorResume(
            @PathVariable Long jobId,
            @RequestParam(defaultValue = "LOW") String impactLevel) throws Exception {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));
        byte[] pdf = resumeTailorService.tailorResume(job, impactLevel);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDisposition(ContentDisposition.builder("attachment")
                .filename("tailored_resume.pdf").build());
        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
    }

    @PostMapping("/{jobId}/cover-letter")
    public ResponseEntity<CoverLetterResponse> generateCoverLetter(@PathVariable Long jobId) throws Exception {
        Job job = jobRepository.findById(jobId)
                .orElseThrow(() -> new RuntimeException("Job not found"));
        CoverLetterResponse response = coverLetterService.generate(job);
        return ResponseEntity.ok(response);
    }
}
