package com.veryplace.storage.internal.provider;

import com.veryplace.storage.FileKey;
import com.veryplace.storage.FileStorage;
import com.veryplace.storage.StorageException;
import java.io.InputStream;
import org.springframework.core.io.Resource;

/** Used while no storage service is connected. It refuses everything, so nobody believes that a file was saved. */
class SwitchedOffStorage implements FileStorage {

    @Override
    public boolean isOn() {
        return false;
    }

    @Override
    public void checkConnection() {
        throw switchedOff();
    }

    @Override
    public void save(FileKey key, Resource content) {
        throw switchedOff();
    }

    @Override
    public InputStream open(FileKey key) {
        throw switchedOff();
    }

    @Override
    public void delete(FileKey key) {
        throw switchedOff();
    }

    private static StorageException switchedOff() {
        return new StorageException("No storage service is connected, so files cannot be used");
    }
}
