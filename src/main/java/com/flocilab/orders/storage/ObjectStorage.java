package com.flocilab.orders.storage;

/**
 * Port for storing binary objects. Business code depends on this abstraction, not on the
 * AWS SDK, so the backing store can change (S3, another cloud, in-memory for tests).
 */
public interface ObjectStorage {

    /**
     * Stores the object, replacing any existing object with the same key.
     *
     * @throws StorageException if the content cannot be read or the store rejects the write
     */
    StoredObject store(StorageRequest request);
}
