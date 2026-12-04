package com.bakeyourtrip.jobs;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Switches on {@code @Scheduled} jobs. Setting {@code byt.jobs.enabled=false} stops the periodic jobs of this
 * service (refund posting, flight status poll, reporting refresh) from running by themselves.
 */
@Configuration
@EnableScheduling
public class SchedulingConfig {
}
