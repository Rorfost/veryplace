package com.veryplace.common.internal.web;

import com.veryplace.common.FrontendProperties;
import com.veryplace.common.TeamProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Lets every module use the address of the website and the email address of the team. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({FrontendProperties.class, TeamProperties.class})
class FrontendConfiguration {}
