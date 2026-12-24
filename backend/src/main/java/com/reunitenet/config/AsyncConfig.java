package com.reunitenet.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/** Turns on @Async. The threads come from Spring Boot's task executor (spring.task.execution.* settings). */
@Configuration
@EnableAsync
public class AsyncConfig { }
