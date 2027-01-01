package com.nkosuo.foundation.config;

import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing
public class AuditingConfig {

    // There is no login yet, so this is the account that runs the application.
    // When a login is added, only this method has to change.
    @Bean
    public AuditorAware<String> currentStaffMember(@Value("${imports.run-by}") String runBy) {
        return () -> Optional.of(runBy);
    }
}
