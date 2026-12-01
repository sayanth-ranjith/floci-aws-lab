package com.flocilab.orders.config;

import java.time.Clock;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.flocilab.orders.storage.ObjectStorage;
import com.flocilab.orders.storage.S3ObjectStorage;

import software.amazon.awssdk.services.s3.S3Client;

/** Wires the {@link ObjectStorage} beans the application uses. */
@Configuration(proxyBeanMethods = false)
public class StorageConfig {

    public static final String INVOICE_STORAGE = "invoiceObjectStorage";

    @Bean(INVOICE_STORAGE)
    ObjectStorage invoiceObjectStorage(S3Client s3Client, AwsProperties properties) {
        return new S3ObjectStorage(s3Client, properties.s3().invoiceBucket());
    }

    /** Injected wherever "now" is needed, so tests can use a fixed clock. */
    @Bean
    Clock clock() {
        return Clock.systemUTC();
    }
}
