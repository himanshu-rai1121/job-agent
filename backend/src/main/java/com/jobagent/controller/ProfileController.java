package com.jobagent.controller;

import com.jobagent.dto.SourceToggleDTO;
import com.jobagent.entity.*;
import com.jobagent.enums.JobSource;
import com.jobagent.repository.*;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.*;
import java.util.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProfileController {

    private final UserProfileRepository userProfileRepo;
    private final SearchPreferenceRepository searchPrefRepo;
    private final SourceConfigRepository sourceConfigRepo;

    @Value("${upload.dir:./uploads}")
    private String uploadDir;

    // ── Profile ──
    @GetMapping("/profile")
    public ResponseEntity<UserProfile> getProfile() {
        return ResponseEntity.ok(userProfileRepo.findAll().stream().findFirst()
                .orElse(UserProfile.builder().build()));
    }

    @PutMapping("/profile")
    public ResponseEntity<UserProfile> updateProfile(@RequestBody UserProfile input) {
        UserProfile profile = userProfileRepo.findAll().stream().findFirst()
                .orElse(new UserProfile());
        if (input.getName() != null) profile.setName(input.getName());
        if (input.getEmail() != null) profile.setEmail(input.getEmail());
        if (input.getPhone() != null) profile.setPhone(input.getPhone());
        if (input.getLinkedinUrl() != null) profile.setLinkedinUrl(input.getLinkedinUrl());
        return ResponseEntity.ok(userProfileRepo.save(profile));
    }

    @PostMapping("/profile/resume")
    public ResponseEntity<Map<String, String>> uploadResume(@RequestParam("file") MultipartFile file) throws Exception {
        Path uploadDirPath = Path.of(uploadDir).toAbsolutePath();
        Files.createDirectories(uploadDirPath);
        String filename = "resume_" + System.currentTimeMillis() + ".pdf";
        Path dest = uploadDirPath.resolve(filename);
        file.transferTo(dest.toFile());

        // Extract text for cover letter generation
        String text = "";
        try (PDDocument doc = Loader.loadPDF(dest.toFile())) {
            text = new PDFTextStripper().getText(doc);
        }

        UserProfile profile = userProfileRepo.findAll().stream().findFirst().orElse(new UserProfile());
        profile.setResumePath(dest.toAbsolutePath().toString());
        profile.setResumeText(text);
        userProfileRepo.save(profile);

        Map<String, String> resp = new HashMap<>();
        resp.put("message", "Resume uploaded successfully");
        resp.put("path", dest.toAbsolutePath().toString());
        return ResponseEntity.ok(resp);
    }

    // ── Search Preferences ──
    @GetMapping("/profile/preferences")
    public ResponseEntity<SearchPreference> getPrefs() {
        return ResponseEntity.ok(searchPrefRepo.findAll().stream().findFirst()
                .orElse(SearchPreference.builder().build()));
    }

    @PutMapping("/profile/preferences")
    public ResponseEntity<SearchPreference> updatePrefs(@RequestBody SearchPreference input) {
        SearchPreference prefs = searchPrefRepo.findAll().stream().findFirst().orElse(new SearchPreference());
        if (input.getKeywords() != null) prefs.setKeywords(input.getKeywords());
        if (input.getLocations() != null) prefs.setLocations(input.getLocations());
        if (input.getExperienceLevel() != null) prefs.setExperienceLevel(input.getExperienceLevel());
        if (input.getIsRemoteOnly() != null) prefs.setIsRemoteOnly(input.getIsRemoteOnly());
        if (input.getTechStack() != null) prefs.setTechStack(input.getTechStack());
        if (input.getMinSalary() != null) prefs.setMinSalary(input.getMinSalary());
        if (input.getMaxSalary() != null) prefs.setMaxSalary(input.getMaxSalary());
        return ResponseEntity.ok(searchPrefRepo.save(prefs));
    }

    // ── Source Toggles ──
    @GetMapping("/sources")
    public ResponseEntity<List<SourceToggleDTO>> getSources() {
        List<SourceToggleDTO> list = sourceConfigRepo.findAll().stream()
                .map(sc -> SourceToggleDTO.builder()
                        .sourceName(sc.getSourceName()).enabled(sc.getEnabled())
                        .apiKey(sc.getApiKey() != null ? "****" : null)
                        .lastScrapedAt(sc.getLastScrapedAt() != null ? sc.getLastScrapedAt().toString() : null)
                        .build())
                .toList();
        return ResponseEntity.ok(list);
    }

    @PutMapping("/sources/{name}/toggle")
    public ResponseEntity<SourceToggleDTO> toggleSource(@PathVariable String name, @RequestBody Map<String, Boolean> body) {
        JobSource source = JobSource.valueOf(name.toUpperCase());
        SourceConfig config = sourceConfigRepo.findBySourceName(source)
                .orElseThrow(() -> new RuntimeException("Source not found: " + name));
        config.setEnabled(body.getOrDefault("enabled", !config.getEnabled()));
        sourceConfigRepo.save(config);
        return ResponseEntity.ok(SourceToggleDTO.builder()
                .sourceName(config.getSourceName()).enabled(config.getEnabled()).build());
    }

    @PutMapping("/sources/{name}/api-key")
    public ResponseEntity<Map<String, String>> setApiKey(@PathVariable String name, @RequestBody Map<String, String> body) {
        JobSource source = JobSource.valueOf(name.toUpperCase());
        SourceConfig config = sourceConfigRepo.findBySourceName(source)
                .orElseThrow(() -> new RuntimeException("Source not found: " + name));
        config.setApiKey(body.get("apiKey"));
        sourceConfigRepo.save(config);
        return ResponseEntity.ok(Map.of("message", "API key updated for " + source.getDisplayName()));
    }
}
