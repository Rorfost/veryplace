package com.veryplace.common.internal.web;

import com.veryplace.common.FrontendProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Lets every module use the address of the website. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(FrontendProperties.class)
class FrontendConfiguration {}
