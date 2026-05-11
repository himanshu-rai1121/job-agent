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

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class ArbeitnowSource implements JobSourceStrategy {

    private static final String API_URL = "https://www.arbeitnow.com/api/job-board-api";
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public JobSource getSourceName() {
        return JobSource.ARBEITNOW;
    }

    @Override
    public boolean requiresApiKey() {
        return false;
    }

    @Override
    public List<JobDTO> fetchJobs(SearchPreference prefs) {
        List<JobDTO> jobs = new ArrayList<>();
        try {
            log.info("Fetching jobs from Arbeitnow...");

            int page = 1;
            int maxPages = 3; // Limit to 3 pages
            String keyword = prefs.getKeywords() != null ? prefs.getKeywords().toLowerCase() : "software developer";

            while (page <= maxPages) {
                String url = API_URL + "?page=" + page;
                String response = restTemplate.getForObject(url, String.class);
                if (response == null) break;

                JsonNode root = objectMapper.readTree(response);
                JsonNode data = root.get("data");
                if (data == null || !data.isArray() || data.isEmpty()) break;

                for (JsonNode node : data) {
                    String title = getTextSafe(node, "title");
                    String company = getTextSafe(node, "company_name");
                    String description = getTextSafe(node, "description");
                    String tagsStr = "";
                    if (node.has("tags") && node.get("tags").isArray()) {
                        List<String> tagList = new ArrayList<>();
                        for (JsonNode tag : node.get("tags")) {
                            tagList.add(tag.asText());
                        }
                        tagsStr = String.join(",", tagList);
                    }

                    // Filter by keyword
                    String searchable = (title + " " + company + " " + description + " " + tagsStr).toLowerCase();
                    boolean matches = false;
                    for (String kw : keyword.split(",")) {
                        if (searchable.contains(kw.trim().toLowerCase())) {
                            matches = true;
                            break;
                        }
                    }
                    if (!matches) continue;

                    String location = getTextSafe(node, "location");
                    boolean remote = node.has("remote") && node.get("remote").asBoolean(false);
                    String jobUrl = getTextSafe(node, "url");
                    if (jobUrl.isEmpty()) {
                        jobUrl = getTextSafe(node, "slug");
                        if (!jobUrl.isEmpty()) {
                            jobUrl = "https://www.arbeitnow.com/view/" + jobUrl;
                        }
                    }

                    LocalDate datePosted = null;
                    if (node.has("created_at") && !node.get("created_at").isNull()) {
                        try {
                            long epoch = node.get("created_at").asLong();
                            datePosted = LocalDate.ofEpochDay(epoch / 86400);
                        } catch (Exception ignored) {}
                    }

                    jobs.add(JobDTO.builder()
                            .title(title)
                            .company(company)
                            .location(location.isEmpty() ? (remote ? "Remote" : "Not specified") : location)
                            .salary("")
                            .externalUrl(jobUrl)
                            .source(JobSource.ARBEITNOW)
                            .description(description)
                            .tags(tagsStr)
                            .isRemote(remote)
                            .datePosted(datePosted)
                            .status(JobStatus.NEW)
                            .build());
                }

                // Check if there are more pages
                JsonNode links = root.get("links");
                if (links != null && links.has("next") && !links.get("next").isNull()) {
                    page++;
                    Thread.sleep(1000); // Rate limit
                } else {
                    break;
                }
            }

            log.info("Arbeitnow: Found {} matching jobs", jobs.size());
        } catch (Exception e) {
            log.error("Error fetching from Arbeitnow: {}", e.getMessage());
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
