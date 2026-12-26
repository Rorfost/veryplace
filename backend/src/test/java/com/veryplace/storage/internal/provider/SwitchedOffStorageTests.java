package com.veryplace.storage.internal.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorage;
import com.veryplace.storage.StorageException;
import org.assertj.core.api.ThrowableAssert.ThrowingCallable;
import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.core.io.ByteArrayResource;

class SwitchedOffStorageTests {

    private final FileKey key = FileKey.create();
    private final FileStorage storage = new SwitchedOffStorage();

    @Test
    void theAppUsesItWhileNoStorageServiceIsConnected() {
        try (var app = new AnnotationConfigApplicationContext("com.veryplace.storage")) {
            assertThat(app.getBean(FileStorage.class).isOn()).isFalse();
        }
    }

    // Nobody may think that a file was saved or deleted when nothing happened.
    @Test
    void refusesEveryActionWithAClearReason() {
        assertRefused(() -> storage.save(key, new ByteArrayResource(new byte[] {1, 2, 3})));
        assertRefused(() -> storage.open(key));
        assertRefused(() -> storage.delete(key));
    }

    private static void assertRefused(ThrowingCallable action) {
        assertThatExceptionOfType(StorageException.class)
                .isThrownBy(action)
                .withMessage("No storage service is connected, so files cannot be used");
    }
}
