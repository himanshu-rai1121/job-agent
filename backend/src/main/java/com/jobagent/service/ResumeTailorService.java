package com.jobagent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobagent.entity.Job;
import com.jobagent.entity.UserProfile;
import com.jobagent.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ResumeTailorService {

    private final UserProfileRepository userProfileRepository;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api-key:}")
    private String geminiApiKey;

    @Value("${gemini.model:gemini-2.5-flash}")
    private String geminiModel;

    @Value("${upload.dir:./uploads}")
    private String uploadDir;

    public byte[] tailorResume(Job job, String impactLevel) throws Exception {
        UserProfile profile = userProfileRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new RuntimeException("No user profile found. Please set up your profile first."));

        if (profile.getResumePath() == null || profile.getResumePath().isBlank()) {
            throw new RuntimeException("No resume uploaded. Please upload your resume in Settings.");
        }

        File resumeFile = new File(profile.getResumePath());
        if (!resumeFile.exists()) throw new RuntimeException("Resume file not found at: " + profile.getResumePath());

        // Extract text from PDF
        String resumeText;
        try (PDDocument doc = Loader.loadPDF(resumeFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            resumeText = stripper.getText(doc);
        }

        // Call Gemini to get skill recommendations
        String prompt = buildPrompt(resumeText, job.getDescription(), impactLevel);
        String aiResponse = callGemini(prompt);

        // Parse AI response and modify PDF
        return modifyResumePdf(resumeFile, aiResponse, impactLevel);
    }

    private String buildPrompt(String resumeText, String jobDescription, String impactLevel) {
        if ("HIGH".equalsIgnoreCase(impactLevel)) {
            return "You are a resume optimization expert. Given this resume and job description:\n\n"
                    + "RESUME TEXT:\n" + resumeText + "\n\n"
                    + "JOB DESCRIPTION:\n" + jobDescription + "\n\n"
                    + "Tasks:\n1. Identify 3-5 skills from the JD the candidate likely has but are MISSING from the resume.\n"
                    + "2. If adding these would overflow, identify least-relevant existing skills to REMOVE.\n"
                    + "3. Rewrite the summary/objective section (max 200 chars) to better align with the JD.\n"
                    + "Return ONLY valid JSON: {\"add\":[\"skill1\"],\"remove\":[\"old1\"],\"newSummary\":\"...\"}";
        }
        return "You are a resume optimization expert. Given this resume and job description:\n\n"
                + "RESUME TEXT:\n" + resumeText + "\n\n"
                + "JOB DESCRIPTION:\n" + jobDescription + "\n\n"
                + "Tasks:\n1. Identify 3-5 skills from the JD the candidate likely has but are MISSING.\n"
                + "2. If adding these would overflow, identify least-relevant existing skills to REMOVE.\n"
                + "Return ONLY valid JSON: {\"add\":[\"skill1\"],\"remove\":[\"old1\"]}";
    }

    private byte[] modifyResumePdf(File originalFile, String aiResponse, String impactLevel) throws Exception {
        // Parse AI suggestions
        JsonNode suggestions = objectMapper.readTree(aiResponse);
        List<String> addSkills = new ArrayList<>();
        List<String> removeSkills = new ArrayList<>();
        if (suggestions.has("add")) suggestions.get("add").forEach(n -> addSkills.add(n.asText()));
        if (suggestions.has("remove")) suggestions.get("remove").forEach(n -> removeSkills.add(n.asText()));

        // For now, create a copy and append skills info as an overlay
        try (PDDocument doc = Loader.loadPDF(originalFile)) {
            PDPage page = doc.getPage(0);
            // Add skills as a subtle annotation at the bottom or in skills section
            try (PDPageContentStream cs = new PDPageContentStream(doc, page, PDPageContentStream.AppendMode.APPEND, true, true)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 9);
                cs.newLineAtOffset(72, 30); // Near bottom
                String skillsText = "Additional Skills: " + String.join(", ", addSkills);
                cs.showText(skillsText);
                cs.endText();
            }

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            doc.save(baos);

            // Also save to uploads for download
            String tailoredPath = uploadDir + "/tailored_resume_" + System.currentTimeMillis() + ".pdf";
            Files.createDirectories(Path.of(uploadDir));
            Files.write(Path.of(tailoredPath), baos.toByteArray());
            log.info("Tailored resume saved to: {}", tailoredPath);

            return baos.toByteArray();
        }
    }

    private String callGemini(String prompt) throws Exception {
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            return "{\"add\":[\"Relevant Skill 1\",\"Relevant Skill 2\"],\"remove\":[]}";
        }
        String url = "https://generativelanguage.googleapis.com/v1beta/models/" + geminiModel
                + ":generateContent?key=" + geminiApiKey;
        String body = objectMapper.writeValueAsString(Map.of("contents",
                List.of(Map.of("parts", List.of(Map.of("text", prompt))))));

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest req = HttpRequest.newBuilder().uri(URI.create(url))
                .header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(body)).build();
        HttpResponse<String> resp = client.send(req, HttpResponse.BodyHandlers.ofString());

        JsonNode root = objectMapper.readTree(resp.body());
        if (root.has("candidates") && root.get("candidates").isArray()) {
            JsonNode text = root.get("candidates").get(0).path("content").path("parts").get(0).path("text");
            String raw = text.asText("");
            // Strip markdown code fences if present
            raw = raw.replaceAll("```json\\s*", "").replaceAll("```\\s*", "").trim();
            return raw;
        }
        throw new RuntimeException("Gemini API returned unexpected response");
    }
}
