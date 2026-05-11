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
public class GlassdoorSource implements JobSourceStrategy {

    @Override
    public JobSource getSourceName() { return JobSource.GLASSDOOR; }

    @Override
    public boolean requiresApiKey() { return false; }

    @Override
    public List<JobDTO> fetchJobs(SearchPreference prefs) {
        List<JobDTO> jobs = new ArrayList<>();
        try {
            log.info("Fetching jobs from Glassdoor...");
            String keyword = prefs.getKeywords() != null ? prefs.getKeywords() : "Software Developer";
            String url = "https://www.glassdoor.com/Job/jobs.htm?sc.keyword="
                    + URLEncoder.encode(keyword, StandardCharsets.UTF_8) + "&fromAge=7";

            Document doc = Jsoup.connect(url)
                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36")
                    .header("Accept-Language", "en-US,en;q=0.9").timeout(15000).get();

            Elements cards = doc.select("li.react-job-listing, ul.job-list li");
            for (Element card : cards) {
                Element titleEl = card.selectFirst("a.jobLink, a[data-test=job-link]");
                Element companyEl = card.selectFirst("div.d-flex .employer-name, span.EmployerProfile_compactEmployerName__LE242");
                Element locEl = card.selectFirst("span.subtle.loc, span[data-test=emp-location]");
                if (titleEl == null) continue;
                String jobUrl = titleEl.attr("href");
                if (!jobUrl.startsWith("http")) jobUrl = "https://www.glassdoor.com" + jobUrl;
                String loc = locEl != null ? locEl.text().trim() : "";
                jobs.add(JobDTO.builder().title(titleEl.text().trim())
                        .company(companyEl != null ? companyEl.text().trim() : "")
                        .location(loc).externalUrl(jobUrl).source(JobSource.GLASSDOOR)
                        .description("").tags("").isRemote(loc.toLowerCase().contains("remote"))
                        .status(JobStatus.NEW).build());
            }
            log.info("Glassdoor: Found {} jobs", jobs.size());
        } catch (Exception e) { log.error("Error fetching from Glassdoor: {}", e.getMessage()); }
        return jobs;
    }
}
