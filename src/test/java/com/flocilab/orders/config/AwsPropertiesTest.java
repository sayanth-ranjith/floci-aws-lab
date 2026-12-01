package com.flocilab.orders.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import software.amazon.awssdk.auth.credentials.AwsCredentialsProvider;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.services.s3.S3Client;

class AwsPropertiesTest {

    private final ApplicationContextRunner runner = new ApplicationContextRunner()
            .withUserConfiguration(AwsConfig.class);

    @Test
    void localSetupUsesStaticCredentials() {
        runner.withPropertyValues(
                        "aws.region=us-east-1",
                        "aws.endpoint=http://localhost:4566",
                        "aws.access-key=test",
                        "aws.secret-key=test",
                        "aws.s3.invoice-bucket=invoices",
                        "aws.s3.path-style-access=true")
                .run(context -> {
                    assertThat(context).hasNotFailed().hasSingleBean(S3Client.class);
                    assertThat(context.getBean(AwsCredentialsProvider.class))
                            .isInstanceOf(StaticCredentialsProvider.class);
                    AwsProperties properties = context.getBean(AwsProperties.class);
                    assertThat(properties.hasEndpointOverride()).isTrue();
                    assertThat(properties.s3().pathStyleAccess()).isTrue();
                });
    }

    @Test
    void realAwsSetupFallsBackToDefaultCredentialChain() {
        runner.withPropertyValues("aws.region=eu-west-1", "aws.s3.invoice-bucket=invoices")
                .run(context -> {
                    assertThat(context).hasNotFailed();
                    assertThat(context.getBean(AwsCredentialsProvider.class))
                            .isInstanceOf(DefaultCredentialsProvider.class);
                    AwsProperties properties = context.getBean(AwsProperties.class);
                    assertThat(properties.hasEndpointOverride()).isFalse();
                    assertThat(properties.s3().pathStyleAccess()).isFalse();
                    assertThat(properties.s3().createBucketsOnStartup()).isFalse();
                });
    }

    @Test
    void failsFastWhenBucketIsMissing() {
        runner.withPropertyValues("aws.region=us-east-1")
                .run(context -> assertThat(context).hasFailed());
    }
}
