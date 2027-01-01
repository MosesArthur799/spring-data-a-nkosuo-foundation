package com.nkosuo.foundation.config;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

// Checked at startup, so the app refuses to run without a name for the audit trail.
@Validated
@ConfigurationProperties("imports")
public record ImportProperties(@NotBlank @Size(max = 100) String runBy) {
}
