package com.medicare.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "medicare.reminders.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
