package com.flocilab.orders.invoice;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Checks the file really is a PDF by its magic bytes ({@code %PDF-}). The client's
 * Content-Type header and file extension are not trusted.
 */
@Component
@Order(2)
class PdfContentValidator implements InvoiceUploadValidator {

    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);

    @Override
    public void validate(InvoiceUpload upload) {
        if (upload.content() == null || upload.size() <= 0) {
            throw new InvalidInvoiceException("Invoice file is empty");
        }
        if (!startsWithPdfMagic(upload)) {
            throw new InvalidInvoiceException("Invoice file must be a PDF");
        }
    }

    private static boolean startsWithPdfMagic(InvoiceUpload upload) {
        try (InputStream in = upload.content().getInputStream()) {
            return Arrays.equals(in.readNBytes(PDF_MAGIC.length), PDF_MAGIC);
        } catch (IOException e) {
            throw new InvalidInvoiceException("Invoice file could not be read", e);
        }
    }
}
