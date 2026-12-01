package com.flocilab.orders.invoice;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.flocilab.orders.config.StorageConfig;
import com.flocilab.orders.storage.ObjectStorage;
import com.flocilab.orders.storage.StorageRequest;
import com.flocilab.orders.storage.StoredObject;

/**
 * Orchestrates an invoice upload: validate, pick the key, store. Each step is delegated to a
 * collaborator, so this class only coordinates.
 */
@Service
class DefaultInvoiceStorageService implements InvoiceStorageService {

    private static final Logger log = LoggerFactory.getLogger(DefaultInvoiceStorageService.class);

    static final String METADATA_ORDER_ID = "order-id";
    static final String METADATA_ORIGINAL_FILENAME = "original-filename";
    private static final int MAX_FILENAME_LENGTH = 255;

    private final List<InvoiceUploadValidator> validators;
    private final InvoiceKeyStrategy keyStrategy;
    private final ObjectStorage storage;

    /** Spring injects the validators sorted by their {@code @Order}. */
    DefaultInvoiceStorageService(
            List<InvoiceUploadValidator> validators,
            InvoiceKeyStrategy keyStrategy,
            @Qualifier(StorageConfig.INVOICE_STORAGE) ObjectStorage storage) {
        this.validators = List.copyOf(validators);
        this.keyStrategy = keyStrategy;
        this.storage = storage;
    }

    @Override
    public InvoiceUploadResponse upload(InvoiceUpload upload) {
        validators.forEach(validator -> validator.validate(upload));

        String key = keyStrategy.keyFor(upload.orderId());
        StoredObject stored = storage.store(new StorageRequest(
                key,
                MediaType.APPLICATION_PDF_VALUE, // safe: the content was verified as a PDF above
                upload.size(),
                metadataFor(upload),
                upload.content()));

        log.info("Stored invoice for order {} at {}/{} ({} bytes)",
                upload.orderId(), stored.bucket(), stored.key(), stored.size());
        return InvoiceUploadResponse.of(upload.orderId(), stored);
    }

    private static Map<String, String> metadataFor(InvoiceUpload upload) {
        Map<String, String> metadata = new LinkedHashMap<>();
        metadata.put(METADATA_ORDER_ID, upload.orderId());
        String filename = sanitizeFilename(upload.originalFilename());
        if (filename != null) {
            metadata.put(METADATA_ORIGINAL_FILENAME, filename);
        }
        return metadata;
    }

    /**
     * S3 user metadata travels as HTTP headers, which must be printable US-ASCII. Drop any
     * client-side directory and replace other characters so an odd filename can't break the upload.
     *
     * @return a header-safe filename, or {@code null} if nothing usable is left
     */
    static String sanitizeFilename(String originalFilename) {
        if (originalFilename == null) {
            return null;
        }
        // Browsers on Windows may send "C:\Users\me\invoice.pdf": keep only the last segment.
        String name = StringUtils.getFilename(originalFilename.replace('\\', '/'));
        if (name == null) {
            return null;
        }
        String safe = name.replaceAll("[^\\x20-\\x7E]", "_").strip();
        if (safe.length() > MAX_FILENAME_LENGTH) {
            safe = safe.substring(0, MAX_FILENAME_LENGTH);
        }
        return safe.isEmpty() ? null : safe;
    }
}
