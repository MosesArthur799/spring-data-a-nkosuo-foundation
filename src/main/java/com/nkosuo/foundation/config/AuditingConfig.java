package com.nkosuo.foundation.config;

import java.util.Optional;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@Configuration
@EnableJpaAuditing
@EnableConfigurationProperties(ImportProperties.class)
public class AuditingConfig {

    // There is no login yet, so this is the account that runs the application.
    // When a login is added, only this method has to change.
    @Bean
    public AuditorAware<String> currentStaffMember(ImportProperties imports) {
        return () -> Optional.of(imports.runBy());
    }
}
