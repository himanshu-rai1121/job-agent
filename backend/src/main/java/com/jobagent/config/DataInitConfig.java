package com.jobagent.config;

import com.jobagent.entity.SearchPreference;
import com.jobagent.entity.SourceConfig;
import com.jobagent.entity.UserProfile;
import com.jobagent.enums.JobSource;
import com.jobagent.repository.SearchPreferenceRepository;
import com.jobagent.repository.SourceConfigRepository;
import com.jobagent.repository.UserProfileRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@RequiredArgsConstructor
@Slf4j
public class DataInitConfig {

    @Bean
    CommandLineRunner initData(
            SourceConfigRepository sourceConfigRepo,
            UserProfileRepository userProfileRepo,
            SearchPreferenceRepository searchPrefRepo
    ) {
        return args -> {
            // Initialize source configs if empty
            if (sourceConfigRepo.count() == 0) {
                log.info("Initializing default source configurations...");
                for (JobSource source : JobSource.values()) {
                    SourceConfig config = SourceConfig.builder()
                            .sourceName(source)
                            .enabled(source != JobSource.JSEARCH) // JSearch OFF by default (needs API key)
                            .build();
                    sourceConfigRepo.save(config);
                }
                log.info("Created {} source configurations", JobSource.values().length);
            }

            // Initialize default user profile if empty
            if (userProfileRepo.count() == 0) {
                log.info("Initializing default user profile...");
                UserProfile profile = UserProfile.builder()
                        .name("")
                        .email("")
                        .coverLetterTone("formal")
                        .build();
                userProfileRepo.save(profile);
            }

            // Initialize default search preferences if empty
            if (searchPrefRepo.count() == 0) {
                log.info("Initializing default search preferences...");
                SearchPreference prefs = SearchPreference.builder()
                        .keywords("Software Developer")
                        .experienceLevel("any")
                        .isRemoteOnly(false)
                        .build();
                searchPrefRepo.save(prefs);
            }
        };
    }
}
