package com.flocilab.orders.storage;

/**
 * Result of a successful store.
 *
 * @param bucket container the object was written to
 * @param key    the object's key
 * @param size   size in bytes
 * @param eTag   content fingerprint returned by the store (without surrounding quotes)
 */
public record StoredObject(String bucket, String key, long size, String eTag) {
}
