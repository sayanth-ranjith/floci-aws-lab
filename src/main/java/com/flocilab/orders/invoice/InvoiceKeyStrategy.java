package com.flocilab.orders.invoice;

/** Decides the storage key for an order's invoice (Strategy). */
public interface InvoiceKeyStrategy {

    String keyFor(String orderId);
}
