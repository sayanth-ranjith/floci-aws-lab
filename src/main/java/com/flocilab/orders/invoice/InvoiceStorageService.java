package com.flocilab.orders.invoice;

/** Use case: store an order's invoice. */
public interface InvoiceStorageService {

    /**
     * Validates and stores the invoice.
     *
     * @throws InvalidInvoiceException if the upload is rejected
     * @throws com.flocilab.orders.storage.StorageException if the storage backend fails
     */
    InvoiceUploadResponse upload(InvoiceUpload upload);
}
