package com.jobagent.service.sources;

import com.jobagent.dto.JobDTO;
import com.jobagent.entity.SearchPreference;
import com.jobagent.enums.JobSource;
import com.jobagent.enums.JobStatus;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Component;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
@Slf4j
public class IndeedSource implements JobSourceStrategy {

    @Override
    public JobSource getSourceName() { return JobSource.INDEED; }

    @Override
    public boolean requiresApiKey() { return false; }

    @Override
    public List<JobDTO> fetchJobs(SearchPreference prefs) {
        List<JobDTO> jobs = new ArrayList<>();
        try {
            log.info("Fetching jobs from Indeed...");
            String keyword = prefs.getKeywords() != null ? prefs.getKeywords() : "Software Developer";
            String location = prefs.getLocations() != null ? prefs.getLocations() : "";
            String url = "https://www.indeed.com/jobs?q=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
                    + "&l=" + URLEncoder.encode(location, StandardCharsets.UTF_8) + "&fromage=7&sort=date";

            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .header("Accept-Language", "en-US,en;q=0.9").timeout(15000).get();

            Elements cards = doc.select("div.job_seen_beacon, div.jobsearch-ResultsList div.result");
            for (Element card : cards) {
                Element titleEl = card.selectFirst("h2.jobTitle a, a.jcs-JobTitle");
                Element companyEl = card.selectFirst("span[data-testid=company-name], span.companyName");
                Element locEl = card.selectFirst("div[data-testid=text-location], div.companyLocation");
                if (titleEl == null) continue;
                String jobUrl = titleEl.attr("href");
                if (!jobUrl.startsWith("http")) jobUrl = "https://www.indeed.com" + jobUrl;
                String loc = locEl != null ? locEl.text().trim() : "";
                jobs.add(JobDTO.builder().title(titleEl.text().trim())
                        .company(companyEl != null ? companyEl.text().trim() : "")
                        .location(loc).externalUrl(jobUrl).source(JobSource.INDEED)
                        .description("").tags("").isRemote(loc.toLowerCase().contains("remote"))
                        .status(JobStatus.NEW).build());
            }
            log.info("Indeed: Found {} jobs", jobs.size());
        } catch (Exception e) { log.error("Error fetching from Indeed: {}", e.getMessage()); }
        return jobs;
    }
}
