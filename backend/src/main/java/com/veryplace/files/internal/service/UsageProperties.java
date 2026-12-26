package com.veryplace.files.internal.service;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.unit.DataSize;

/**
 * How much the plans of our services allow for the whole app. See "Watch the Free Plans" in docs/SETUP.md.
 *
 * @param maxFiles the space in the storage service
 * @param maxFilesPerUser {@code null} means that one user has no limit
 * @param maxTraffic uploads and downloads of files in 30 days
 * @param maxDatabase the size of the database. We only warn, because PostgreSQL itself refuses more
 * @param teamEmail gets a warning before something is used up. Without it, the warning is only in the logs
 */
@ConfigurationProperties("veryplace.usage")
record UsageProperties(
        @DefaultValue("2800MB") DataSize maxFiles,
        DataSize maxFilesPerUser,
        @DefaultValue("19000MB") DataSize maxTraffic,
        @DefaultValue("950MB") DataSize maxDatabase,
        @DefaultValue("") String teamEmail) {}
