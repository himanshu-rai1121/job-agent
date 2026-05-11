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
public class LinkedInSource implements JobSourceStrategy {

    private static final String BASE_URL = "https://www.linkedin.com/jobs/search/";

    @Override
    public JobSource getSourceName() { return JobSource.LINKEDIN; }

    @Override
    public boolean requiresApiKey() { return false; }

    @Override
    public List<JobDTO> fetchJobs(SearchPreference prefs) {
        List<JobDTO> jobs = new ArrayList<>();
        try {
            log.info("Fetching jobs from LinkedIn...");
            String keyword = prefs.getKeywords() != null ? prefs.getKeywords() : "Software Developer";
            String location = prefs.getLocations() != null ? prefs.getLocations() : "";
            String url = BASE_URL + "?keywords=" + URLEncoder.encode(keyword, StandardCharsets.UTF_8)
                    + "&location=" + URLEncoder.encode(location, StandardCharsets.UTF_8) + "&f_TPR=r604800";
            if (Boolean.TRUE.equals(prefs.getIsRemoteOnly())) url += "&f_WT=2";

            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .header("Accept-Language", "en-US,en;q=0.9").timeout(15000).get();

            Elements cards = doc.select("div.base-card, div.job-search-card");
            for (Element card : cards) {
                Element titleEl = card.selectFirst("h3.base-search-card__title");
                Element companyEl = card.selectFirst("h4.base-search-card__subtitle");
                Element locEl = card.selectFirst("span.job-search-card__location");
                Element linkEl = card.selectFirst("a.base-card__full-link");
                if (titleEl == null || linkEl == null) continue;
                String jobUrl = linkEl.attr("href");
                if (jobUrl.contains("?")) jobUrl = jobUrl.substring(0, jobUrl.indexOf("?"));
                String loc = locEl != null ? locEl.text().trim() : "";
                jobs.add(JobDTO.builder().title(titleEl.text().trim()).company(companyEl != null ? companyEl.text().trim() : "")
                        .location(loc).externalUrl(jobUrl).source(JobSource.LINKEDIN).description("")
                        .tags("").isRemote(loc.toLowerCase().contains("remote")).status(JobStatus.NEW).build());
            }
            log.info("LinkedIn: Found {} jobs", jobs.size());
        } catch (Exception e) { log.error("Error fetching from LinkedIn: {}", e.getMessage()); }
        return jobs;
    }
}
