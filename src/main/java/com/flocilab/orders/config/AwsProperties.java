package com.flocilab.orders.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.util.Assert;
import org.springframework.util.StringUtils;

/**
 * Type-safe binding of the {@code aws.*} properties.
 * <p>
 * Endpoint and static credentials are optional: leave them blank on real AWS so the SDK
 * resolves the endpoint from the region and credentials from the default provider chain.
 */
@ConfigurationProperties(prefix = "aws")
public record AwsProperties(
        String region,
        String endpoint,
        String accessKey,
        String secretKey,
        S3 s3) {

    public AwsProperties {
        Assert.hasText(region, "aws.region must be set");
        Assert.notNull(s3, "aws.s3.* properties must be set");
    }

    public boolean hasEndpointOverride() {
        return StringUtils.hasText(endpoint);
    }

    public boolean hasStaticCredentials() {
        return StringUtils.hasText(accessKey) && StringUtils.hasText(secretKey);
    }

    /**
     * @param invoiceBucket          bucket that stores invoice PDFs
     * @param pathStyleAccess        {@code true} for emulators like Floci (no per-bucket DNS)
     * @param createBucketsOnStartup create missing buckets when the app starts (handy locally)
     */
    public record S3(
            String invoiceBucket,
            @DefaultValue("false") boolean pathStyleAccess,
            @DefaultValue("false") boolean createBucketsOnStartup) {

        public S3 {
            Assert.hasText(invoiceBucket, "aws.s3.invoice-bucket must be set");
        }
    }
}
