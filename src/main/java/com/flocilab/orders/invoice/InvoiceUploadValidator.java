package com.flocilab.orders.invoice;

/**
 * One validation rule for an {@link InvoiceUpload} (Strategy). New rules are added as new
 * beans without touching the service; run order is set with
 * {@link org.springframework.core.annotation.Order @Order}.
 */
public interface InvoiceUploadValidator {

    /** @throws InvalidInvoiceException if the upload breaks this rule */
    void validate(InvoiceUpload upload);
}
