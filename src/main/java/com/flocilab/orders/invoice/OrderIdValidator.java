package com.flocilab.orders.invoice;

import java.util.regex.Pattern;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * The order id becomes part of the S3 key, so only allow a safe character set. This blocks
 * values like {@code ../x} or {@code a/b} that would place the object under an unexpected key.
 */
@Component
@Order(1)
class OrderIdValidator implements InvoiceUploadValidator {

    private static final Pattern VALID_ORDER_ID = Pattern.compile("[A-Za-z0-9_-]{1,64}");

    @Override
    public void validate(InvoiceUpload upload) {
        String orderId = upload.orderId();
        if (orderId == null || !VALID_ORDER_ID.matcher(orderId).matches()) {
            throw new InvalidInvoiceException(
                    "Order id must be 1-64 characters of letters, digits, '-' or '_'");
        }
    }
}
