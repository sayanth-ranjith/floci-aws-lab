package com.flocilab.orders.invoice;

import org.springframework.core.io.InputStreamSource;

/**
 * An invoice file to upload for an order. Deliberately free of web types (no MultipartFile)
 * so the service layer does not depend on Spring MVC.
 *
 * @param orderId          the order the invoice belongs to
 * @param originalFilename filename sent by the client, may be {@code null}
 * @param size             size in bytes
 * @param content          the file content; must be openable more than once
 */
public record InvoiceUpload(String orderId, String originalFilename, long size, InputStreamSource content) {
}
