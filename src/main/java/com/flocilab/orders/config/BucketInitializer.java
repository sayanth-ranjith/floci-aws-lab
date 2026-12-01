package com.flocilab.orders.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBooleanProperty;
import org.springframework.stereotype.Component;

import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.BucketAlreadyOwnedByYouException;
import software.amazon.awssdk.services.s3.model.CreateBucketConfiguration;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;

/**
 * Creates the configured buckets on startup if they are missing.
 * Enabled with {@code aws.s3.create-buckets-on-startup=true}; on real AWS buckets should
 * come from infrastructure-as-code instead.
 */
@Component
@ConditionalOnBooleanProperty("aws.s3.create-buckets-on-startup")
class BucketInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(BucketInitializer.class);

    private final S3Client s3Client;
    private final AwsProperties properties;

    BucketInitializer(S3Client s3Client, AwsProperties properties) {
        this.s3Client = s3Client;
        this.properties = properties;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureBucketExists(properties.s3().invoiceBucket());
    }

    private void ensureBucketExists(String bucket) {
        try {
            s3Client.headBucket(b -> b.bucket(bucket));
            log.info("S3 bucket '{}' already exists", bucket);
        } catch (NoSuchBucketException e) {
            createBucket(bucket);
        }
    }

    private void createBucket(String bucket) {
        CreateBucketRequest.Builder request = CreateBucketRequest.builder().bucket(bucket);
        // us-east-1 is the default location and must NOT be sent as a location constraint.
        Region region = Region.of(properties.region());
        if (!Region.US_EAST_1.equals(region)) {
            request.createBucketConfiguration(
                    CreateBucketConfiguration.builder().locationConstraint(region.id()).build());
        }
        try {
            s3Client.createBucket(request.build());
            log.info("Created S3 bucket '{}'", bucket);
        } catch (BucketAlreadyOwnedByYouException e) {
            // Another instance created it between our head and create calls: that's fine.
            log.info("S3 bucket '{}' was created concurrently", bucket);
        }
    }
}
