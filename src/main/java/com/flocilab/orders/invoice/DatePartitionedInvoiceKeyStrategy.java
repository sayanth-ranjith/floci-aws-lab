package com.flocilab.orders.invoice;

import java.time.Clock;
import java.time.LocalDate;

import org.springframework.stereotype.Component;

/**
 * Keys like {@code invoices/2026/11/ORD-1001.pdf} (upload month, in the clock's zone), so a
 * prefix listing of {@code invoices/2026/11/} returns one month's invoices.
 */
@Component
class DatePartitionedInvoiceKeyStrategy implements InvoiceKeyStrategy {

    private final Clock clock;

    DatePartitionedInvoiceKeyStrategy(Clock clock) {
        this.clock = clock;
    }

    @Override
    public String keyFor(String orderId) {
        LocalDate today = LocalDate.now(clock);
        return String.format("invoices/%04d/%02d/%s.pdf", today.getYear(), today.getMonthValue(), orderId);
    }
}
