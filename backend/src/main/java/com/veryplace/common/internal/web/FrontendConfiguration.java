package com.veryplace.common.internal.web;

import com.veryplace.common.FrontendProperties;
import com.veryplace.common.SupportProperties;
import com.veryplace.common.TeamProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Lets every module use the address of the website and our email addresses. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties({FrontendProperties.class, TeamProperties.class, SupportProperties.class})
class FrontendConfiguration {}
