package com.veryplace.storage.internal.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import com.veryplace.storage.FileStorage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.jdbc.core.simple.JdbcClient;

class StorageProviderConfigurationTests {

    private static final String KEY = "veryplace.storage.imagekit.private-key=private_secret";
    private static final String ENDPOINT = "veryplace.storage.imagekit.url-endpoint=https://ik.imagekit.io/veryplace";

    private final ApplicationContextRunner app = new ApplicationContextRunner()
            .withUserConfiguration(StorageProviderConfiguration.class)
            .withBean(JdbcClient.class, () -> mock(JdbcClient.class));

    @Test
    void filesAreOffWithoutSettings() {
        app.run(context -> assertThat(context.getBean(FileStorage.class)).isInstanceOf(SwitchedOffStorage.class));
    }

    @Test
    void usesImageKitWithBothSettings() {
        app.withPropertyValues(KEY, ENDPOINT)
                .run(context -> assertThat(context.getBean(FileStorage.class)).isInstanceOf(ImageKitStorage.class));
    }

    /** Better at the start than at the first upload of a user. */
    @ParameterizedTest
    @ValueSource(strings = {KEY, ENDPOINT})
    void doesNotStartWithHalfOfTheSettings(String onlyOne) {
        app.withPropertyValues(onlyOne)
                .run(context -> assertThat(context)
                        .getFailure()
                        .rootCause()
                        .hasMessage("ImageKit needs both IMAGEKIT_PRIVATE_KEY and IMAGEKIT_URL_ENDPOINT"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "/", "a/b", "My Folder", "../other"})
    void doesNotStartWithAWrongFolder(String folder) {
        app.withPropertyValues(KEY, ENDPOINT, "veryplace.storage.imagekit.folder=" + folder)
                .run(context -> assertThat(context)
                        .getFailure()
                        .rootCause()
                        .hasMessage("IMAGEKIT_FOLDER can have only small letters, numbers and \"-\""));
    }

    @Test
    void theKeyNeverAppearsInTheLogs() {
        app.withPropertyValues(KEY, ENDPOINT)
                .run(context -> assertThat(
                                context.getBean(ImageKitProperties.class).toString())
                        .isEqualTo("ImageKitProperties[isOn=true]"));
    }
}
