package com.reunitenet.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on @Async and @Scheduled. Spring Boot supplies the threads (spring.task.execution.* and spring.task.scheduling.*). */
@Configuration
@EnableAsync
@EnableScheduling
public class BackgroundConfig { }
