package com.veryplace.storage.internal.provider;

import com.veryplace.storage.FileStorage;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.simple.JdbcClient;

/** Chooses the storage service from the settings. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(ImageKitProperties.class)
class StorageProviderConfiguration {

    @Bean
    FileStorage fileStorage(ImageKitProperties imageKit, JdbcClient jdbc) {
        return imageKit.isOn() ? new ImageKitStorage(imageKit, new StoredFiles(jdbc)) : new SwitchedOffStorage();
    }
}
