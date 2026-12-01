package com.flocilab.orders.storage;

import java.io.IOException;
import java.io.InputStream;

import org.springframework.util.Assert;

import software.amazon.awssdk.core.exception.SdkException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

/**
 * {@link ObjectStorage} adapter backed by a single S3 bucket.
 * This is the only place that translates our storage model into S3 SDK calls.
 */
public class S3ObjectStorage implements ObjectStorage {

    private final S3Client s3Client;
    private final String bucket;

    public S3ObjectStorage(S3Client s3Client, String bucket) {
        Assert.notNull(s3Client, "s3Client must not be null");
        Assert.hasText(bucket, "bucket must not be empty");
        this.s3Client = s3Client;
        this.bucket = bucket;
    }

    @Override
    public StoredObject store(StorageRequest request) {
        PutObjectRequest putRequest = PutObjectRequest.builder()
                .bucket(bucket)
                .key(request.key())
                .contentType(request.contentType())
                .metadata(request.metadata())
                .build();

        // The SDK does not close streams passed to fromInputStream, so we do.
        try (InputStream content = request.content().getInputStream()) {
            PutObjectResponse response = s3Client.putObject(
                    putRequest, RequestBody.fromInputStream(content, request.contentLength()));
            return new StoredObject(bucket, request.key(), request.contentLength(), unquote(response.eTag()));
        } catch (IOException e) {
            throw new StorageException("Could not read content for key '" + request.key() + "'", e);
        } catch (SdkException e) {
            throw new StorageException(
                    "Failed to store key '" + request.key() + "' in bucket '" + bucket + "'", e);
        }
    }

    private static String unquote(String eTag) {
        if (eTag != null && eTag.length() >= 2 && eTag.startsWith("\"") && eTag.endsWith("\"")) {
            return eTag.substring(1, eTag.length() - 1);
        }
        return eTag;
    }
}
