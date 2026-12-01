package com.flocilab.orders.invoice;

/** The client sent an invoice we refuse to store. Mapped to HTTP 400. */
public class InvalidInvoiceException extends RuntimeException {

    public InvalidInvoiceException(String message) {
        super(message);
    }

    public InvalidInvoiceException(String message, Throwable cause) {
        super(message, cause);
    }
}
