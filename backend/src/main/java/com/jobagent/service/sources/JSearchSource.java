package com.jobagent.service.sources;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.jobagent.dto.JobDTO;
import com.jobagent.entity.SearchPreference;
import com.jobagent.enums.JobSource;
import com.jobagent.enums.JobStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class JSearchSource implements JobSourceStrategy {

    private static final String API_URL = "https://jsearch.p.rapidapi.com/search";
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${rapidapi.key:}")
    private String rapidApiKey;

    @Override
    public JobSource getSourceName() {
        return JobSource.JSEARCH;
    }

    @Override
    public boolean requiresApiKey() {
        return true;
    }

    @Override
    public List<JobDTO> fetchJobs(SearchPreference prefs) {
        List<JobDTO> jobs = new ArrayList<>();

        if (rapidApiKey == null || rapidApiKey.isBlank()) {
            log.warn("JSearch: Skipping — no RapidAPI key configured");
            return jobs;
        }

        try {
            log.info("Fetching jobs from JSearch (RapidAPI)...");

            String keyword = prefs.getKeywords() != null ? prefs.getKeywords() : "Software Developer";
            String location = prefs.getLocations() != null ? prefs.getLocations() : "";
            Boolean remoteOnly = prefs.getIsRemoteOnly();

            String query = keyword;
            if (!location.isEmpty()) {
                query += " in " + location;
            }
            if (Boolean.TRUE.equals(remoteOnly)) {
                query += " remote";
            }

            String url = API_URL + "?query=" + java.net.URLEncoder.encode(query, "UTF-8")
                    + "&page=1&num_pages=1&date_posted=month";

            HttpHeaders headers = new HttpHeaders();
            headers.set("X-RapidAPI-Key", rapidApiKey);
            headers.set("X-RapidAPI-Host", "jsearch.p.rapidapi.com");
            HttpEntity<String> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.GET, entity, String.class);

            if (response.getStatusCode() != HttpStatus.OK || response.getBody() == null) {
                log.warn("JSearch: Bad response status {}", response.getStatusCode());
                return jobs;
            }

            JsonNode root = objectMapper.readTree(response.getBody());
            JsonNode data = root.get("data");
            if (data == null || !data.isArray()) return jobs;

            for (JsonNode node : data) {
                String title = getTextSafe(node, "job_title");
                String company = getTextSafe(node, "employer_name");
                String jobLocation = getTextSafe(node, "job_city");
                if (jobLocation.isEmpty()) jobLocation = getTextSafe(node, "job_country");
                boolean isRemote = node.has("job_is_remote") && node.get("job_is_remote").asBoolean(false);
                if (isRemote && jobLocation.isEmpty()) jobLocation = "Remote";

                String jobUrl = getTextSafe(node, "job_apply_link");
                if (jobUrl.isEmpty()) jobUrl = getTextSafe(node, "job_google_link");

                String description = getTextSafe(node, "job_description");
                String salary = "";
                if (node.has("job_min_salary") && !node.get("job_min_salary").isNull()) {
                    salary = "$" + node.get("job_min_salary").asInt();
                    if (node.has("job_max_salary") && !node.get("job_max_salary").isNull()) {
                        salary += " - $" + node.get("job_max_salary").asInt();
                    }
                }

                String logo = getTextSafe(node, "employer_logo");
                String employmentType = getTextSafe(node, "job_employment_type");

                LocalDate datePosted = null;
                if (node.has("job_posted_at_datetime_utc") && !node.get("job_posted_at_datetime_utc").isNull()) {
                    try {
                        String dateStr = node.get("job_posted_at_datetime_utc").asText();
                        datePosted = LocalDate.parse(dateStr.substring(0, 10));
                    } catch (Exception ignored) {}
                }

                if (jobUrl.isEmpty()) continue;

                jobs.add(JobDTO.builder()
                        .title(title)
                        .company(company)
                        .location(jobLocation)
                        .salary(salary)
                        .externalUrl(jobUrl)
                        .source(JobSource.JSEARCH)
                        .description(description)
                        .tags(employmentType)
                        .isRemote(isRemote)
                        .datePosted(datePosted)
                        .status(JobStatus.NEW)
                        .companyLogo(logo)
                        .build());
            }

            log.info("JSearch: Found {} jobs", jobs.size());
        } catch (Exception e) {
            log.error("Error fetching from JSearch: {}", e.getMessage());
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
