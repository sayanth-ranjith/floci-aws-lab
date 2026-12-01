package com.flocilab.orders.invoice;

import com.flocilab.orders.storage.StoredObject;

/** JSON body returned after a successful upload. */
public record InvoiceUploadResponse(String orderId, String bucket, String key, long size, String eTag) {

    static InvoiceUploadResponse of(String orderId, StoredObject stored) {
        return new InvoiceUploadResponse(orderId, stored.bucket(), stored.key(), stored.size(), stored.eTag());
    }
}
