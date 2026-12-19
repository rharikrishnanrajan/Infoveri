package com.legaldms.dmsbackend.storage;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;

/**
 * Private object storage abstraction. Object names are storage paths generated
 * by the application, never client file names.
 */
public interface StorageService {

    void upload(String objectName, Path file);

    /**
     * Streams the stored object into the callback while the HTTP response is
     * open. The callback must consume what it needs before returning.
     */
    <T> T download(String objectName, StreamReader<T> reader) throws IOException;

    void delete(String objectName);

    @FunctionalInterface
    interface StreamReader<T> {
        T read(InputStream input) throws IOException;
    }
}
