package com.jobagent.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobagent.dto.CoverLetterResponse;
import com.jobagent.entity.Job;
import com.jobagent.entity.UserProfile;
import com.jobagent.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class CoverLetterService {

    private final UserProfileRepository userProfileRepository;
    private final ObjectMapper objectMapper;

    @Value("${gemini.api-key:}")
    private String geminiApiKey;

    @Value("${gemini.model:gemini-2.5-flash}")
    private String geminiModel;

    public CoverLetterResponse generate(Job job) throws Exception {
        UserProfile profile = userProfileRepository.findAll().stream().findFirst()
                .orElseThrow(() -> new RuntimeException("No user profile found"));

        String prompt = buildPrompt(profile, job);
        String coverLetter = callGemini(prompt);

        return CoverLetterResponse.builder()
                .coverLetter(coverLetter)
                .jobTitle(job.getTitle())
                .company(job.getCompany())
                .build();
    }

    private String buildPrompt(UserProfile profile, Job job) {
        String resumeInfo = profile.getResumeText() != null ? profile.getResumeText() : "Not provided";
        return "You are a professional career coach. Write a formal cover letter.\n\n"
                + "CANDIDATE: " + nvl(profile.getName()) + "\n"
                + "Email: " + nvl(profile.getEmail()) + " | Phone: " + nvl(profile.getPhone())
                + " | LinkedIn: " + nvl(profile.getLinkedinUrl()) + "\n\n"
                + "RESUME:\n" + resumeInfo + "\n\n"
                + "JOB TITLE: " + job.getTitle() + "\nCOMPANY: " + job.getCompany() + "\n"
                + "JOB DESCRIPTION:\n" + nvl(job.getDescription()) + "\n\n"
                + "Structure:\n"
                + "1. Header with candidate info and today's date\n"
                + "2. Dear Hiring Team,\n"
                + "3. Para 1: Hook — enthusiasm for role + what's impressive about the company\n"
                + "4. Para 2: 2-3 relevant achievements matching JD, with metrics\n"
                + "5. Para 3: Cultural fit + unique value\n"
                + "6. Para 4: Closing — availability + call to action\n"
                + "7. Sincerely, " + nvl(profile.getName()) + "\n\n"
                + "Tone: Professional and formal. Length: 250-350 words. Return ONLY the cover letter text.";
    }

    private String callGemini(String prompt) throws Exception {
        if (geminiApiKey == null || geminiApiKey.isBlank()) {
            return "Dear Hiring Team,\n\nI am writing to express my strong interest in this position. "
                    + "[Gemini API key not configured — please add your API key in Settings to generate personalized cover letters.]\n\n"
                    + "Sincerely,\n[Your Name]";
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
            return root.get("candidates").get(0).path("content").path("parts").get(0).path("text").asText("");
        }
        throw new RuntimeException("Gemini API returned unexpected response");
    }

    private String nvl(String s) { return s != null ? s : ""; }
}
