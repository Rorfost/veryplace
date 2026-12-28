package com.veryplace.storage;

import java.io.ByteArrayInputStream;
import java.io.FilterInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.core.io.Resource;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/** Replaces the storage service, because the tests must not call the real one. */
@TestConfiguration(proxyBeanMethods = false)
public class FileStorageTestConfiguration {

    @Bean
    @Primary
    FakeFileStorage fakeFileStorage() {
        return new FakeFileStorage();
    }

    /** Keeps the files in memory. */
    public static class FakeFileStorage implements FileStorage {

        private final Map<FileKey, byte[]> files = new ConcurrentHashMap<>();
        private final AtomicInteger openStreams = new AtomicInteger();

        private volatile boolean isOn;
        private volatile boolean isBroken;
        private volatile boolean cannotDelete;
        private volatile boolean breaksInTheMiddle;

        FakeFileStorage() {
            reset();
        }

        public void reset() {
            isOn = true;
            isBroken = false;
            cannotDelete = false;
            breaksInTheMiddle = false;
        }

        public void switchOff() {
            isOn = false;
        }

        public void breakDown() {
            isBroken = true;
        }

        public void refuseToDelete() {
            cannotDelete = true;
        }

        public void breakEveryDownloadInTheMiddle() {
            breaksInTheMiddle = true;
        }

        /** Downloads that nobody closed yet. Each one keeps a connection to the real service. */
        public int openStreams() {
            return openStreams.get();
        }

        /** Empty when the storage does not have this file. */
        public byte[] contentOf(FileKey key) {
            return files.get(key);
        }

        public int size() {
            return files.size();
        }

        @Override
        public boolean isOn() {
            return isOn;
        }

        @Override
        public void checkConnection() {
            checkTheCall();
        }

        @Override
        public void save(FileKey key, Resource content) {
            checkTheCall();

            byte[] bytes = read(content);
            files.put(key, bytes);

            // Like ImageKit, which keeps a web page but never gives it back.
            if (new String(bytes, StandardCharsets.ISO_8859_1).startsWith("<!doctype html>")) {
                throw new UnsupportedContentException("Expected by the test");
            }
        }

        @Override
        public InputStream open(FileKey key) {
            checkTheCall();

            if (!files.containsKey(key)) {
                throw new StorageException("The test has no such file");
            }

            openStreams.incrementAndGet();

            return new CountedStream(files.get(key));
        }

        @Override
        public void delete(FileKey key) {
            checkTheCall();

            if (cannotDelete) {
                throw new StorageException("Expected by the test");
            }

            files.remove(key);
        }

        private void checkTheCall() {
            // The real service can take seconds, and there are only a few database connections.
            if (TransactionSynchronizationManager.isActualTransactionActive()) {
                throw new IllegalStateException("Never call the storage inside a transaction");
            }

            if (isBroken) {
                throw new StorageException("Expected by the test");
            }
        }

        /** Breaks in the middle when the test wants it, like a connection to the real service. */
        private class CountedStream extends FilterInputStream {

            private int left;

            CountedStream(byte[] content) {
                super(new ByteArrayInputStream(content));
                left = breaksInTheMiddle ? content.length / 2 : Integer.MAX_VALUE;
            }

            @Override
            public int read(byte[] target, int start, int length) throws IOException {
                if (left <= 0) {
                    throw new IOException("Expected by the test");
                }

                int count = super.read(target, start, Math.min(length, left));
                left -= count;

                return count;
            }

            @Override
            public void close() throws IOException {
                openStreams.decrementAndGet();
                super.close();
            }
        }

        private static byte[] read(Resource content) {
            try {
                return content.getContentAsByteArray();
            } catch (IOException exception) {
                throw new IllegalStateException(exception);
            }
        }
    }
}
