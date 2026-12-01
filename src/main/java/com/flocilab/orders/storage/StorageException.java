package com.flocilab.orders.storage;

/** Thrown when an object could not be stored. Wraps provider-specific exceptions. */
public class StorageException extends RuntimeException {

    public StorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
