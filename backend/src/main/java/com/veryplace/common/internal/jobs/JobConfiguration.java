package com.veryplace.common.internal.jobs;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Lets {@link DefaultBackgroundJobs} plan the jobs. {@code application.yaml} says how many can run at once. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class JobConfiguration {}
