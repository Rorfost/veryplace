package com.veryplace.common.internal.jobs;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Turns on {@code @Scheduled} for all modules. {@code application.yaml} says how many jobs can run at once. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class JobConfiguration {}
