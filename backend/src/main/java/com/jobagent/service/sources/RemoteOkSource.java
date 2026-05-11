package com.jobagent.service.sources;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobagent.dto.JobDTO;
import com.jobagent.entity.SearchPreference;
import com.jobagent.enums.JobSource;
import com.jobagent.enums.JobStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class RemoteOkSource implements JobSourceStrategy {

    private static final String API_URL = "https://remoteok.com/api";
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public JobSource getSourceName() {
        return JobSource.REMOTEOK;
    }

    @Override
    public boolean requiresApiKey() {
        return false;
    }

    @Override
    public List<JobDTO> fetchJobs(SearchPreference prefs) {
        List<JobDTO> jobs = new ArrayList<>();
        try {
            log.info("Fetching jobs from RemoteOK...");
            String response = restTemplate.getForObject(API_URL, String.class);
            if (response == null) return jobs;

            JsonNode root = objectMapper.readTree(response);
            if (!root.isArray()) return jobs;

            String keyword = prefs.getKeywords() != null ? prefs.getKeywords().toLowerCase() : "software developer";

            for (JsonNode node : root) {
                // First element is metadata, skip it
                if (!node.has("id") || !node.has("position")) continue;

                String position = getTextSafe(node, "position");
                String company = getTextSafe(node, "company");
                String description = getTextSafe(node, "description");
                String tags = "";
                if (node.has("tags") && node.get("tags").isArray()) {
                    List<String> tagList = new ArrayList<>();
                    for (JsonNode tag : node.get("tags")) {
                        tagList.add(tag.asText());
                    }
                    tags = String.join(",", tagList);
                }

                // Filter by keyword
                String searchable = (position + " " + company + " " + description + " " + tags).toLowerCase();
                boolean matches = false;
                for (String kw : keyword.split(",")) {
                    if (searchable.contains(kw.trim().toLowerCase())) {
                        matches = true;
                        break;
                    }
                }
                if (!matches) continue;

                LocalDate datePosted = null;
                if (node.has("epoch") && !node.get("epoch").isNull()) {
                    try {
                        long epoch = node.get("epoch").asLong();
                        datePosted = Instant.ofEpochSecond(epoch).atZone(ZoneId.systemDefault()).toLocalDate();
                    } catch (Exception ignored) {}
                }

                String url = getTextSafe(node, "url");
                if (url.isEmpty() && node.has("id")) {
                    url = "https://remoteok.com/remote-jobs/" + node.get("id").asText();
                }

                String logo = getTextSafe(node, "company_logo");
                String salary = "";
                if (node.has("salary_min") && !node.get("salary_min").isNull()) {
                    salary = "$" + node.get("salary_min").asText();
                    if (node.has("salary_max") && !node.get("salary_max").isNull()) {
                        salary += " - $" + node.get("salary_max").asText();
                    }
                }
                String location = getTextSafe(node, "location");
                if (location.isEmpty()) location = "Remote";

                jobs.add(JobDTO.builder()
                        .title(position)
                        .company(company)
                        .location(location)
                        .salary(salary)
                        .externalUrl(url)
                        .source(JobSource.REMOTEOK)
                        .description(description)
                        .tags(tags)
                        .isRemote(true)
                        .datePosted(datePosted)
                        .status(JobStatus.NEW)
                        .companyLogo(logo)
                        .build());
            }

            log.info("RemoteOK: Found {} matching jobs", jobs.size());
        } catch (Exception e) {
            log.error("Error fetching from RemoteOK: {}", e.getMessage());
        }
        return jobs;
    }

    private String getTextSafe(JsonNode node, String field) {
        if (node.has(field) && !node.get(field).isNull()) {
            return node.get(field).asText("");
        }
        return "";
    }
}
