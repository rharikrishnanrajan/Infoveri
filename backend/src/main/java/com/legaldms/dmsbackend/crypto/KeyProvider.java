package com.legaldms.dmsbackend.crypto;

import javax.crypto.SecretKey;

/**
 * Resolves 256-bit AES KEKs by id. Implementations must never log key material.
 */
public interface KeyProvider {

    /**
     * Key id used for new files.
     */
    String getActiveKeyId();

    /**
     * Returns the AES key for the given id, or throws when it is not configured.
     */
    SecretKey getKey(String keyId);
}
