package com.flocilab.orders.storage;

import java.util.Map;

import org.springframework.core.io.InputStreamSource;
import org.springframework.util.Assert;

/**
 * What to store and under which key. Content is an {@link InputStreamSource} so the storage
 * implementation opens (and closes) the stream itself and the bytes are streamed, not buffered.
 */
public record StorageRequest(
        String key,
        String contentType,
        long contentLength,
        Map<String, String> metadata,
        InputStreamSource content) {

    public StorageRequest {
        Assert.hasText(key, "key must not be empty");
        Assert.hasText(contentType, "contentType must not be empty");
        Assert.isTrue(contentLength >= 0, "contentLength must not be negative");
        Assert.notNull(content, "content must not be null");
        metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }
}
