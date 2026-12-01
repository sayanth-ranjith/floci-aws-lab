package com.flocilab.orders.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.ByteArrayResource;

import com.flocilab.orders.storage.ObjectStorage;
import com.flocilab.orders.storage.StorageException;
import com.flocilab.orders.storage.StorageRequest;
import com.flocilab.orders.storage.StoredObject;

class DefaultInvoiceStorageServiceTest {

    private static final byte[] PDF = "%PDF-1.7\nhello".getBytes();
    private static final Clock FIXED_CLOCK = Clock.fixed(Instant.parse("2026-11-15T10:00:00Z"), ZoneOffset.UTC);

    private ObjectStorage storage;
    private DefaultInvoiceStorageService service;

    @BeforeEach
    void setUp() {
        storage = mock(ObjectStorage.class);
        service = new DefaultInvoiceStorageService(
                List.of(new OrderIdValidator(), new PdfContentValidator()),
                new DatePartitionedInvoiceKeyStrategy(FIXED_CLOCK),
                storage);
    }

    @Test
    void storesValidPdfUnderDatePartitionedKey() throws Exception {
        when(storage.store(any())).thenAnswer(inv -> {
            StorageRequest r = inv.getArgument(0);
            return new StoredObject("invoices", r.key(), r.contentLength(), "etag-1");
        });

        InvoiceUploadResponse response = service.upload(upload("ORD-1001", "invoice-ORD-1001.pdf", PDF));

        ArgumentCaptor<StorageRequest> captor = ArgumentCaptor.forClass(StorageRequest.class);
        verify(storage).store(captor.capture());
        StorageRequest request = captor.getValue();
        assertThat(request.key()).isEqualTo("invoices/2026/11/ORD-1001.pdf");
        assertThat(request.contentType()).isEqualTo("application/pdf");
        assertThat(request.contentLength()).isEqualTo(PDF.length);
        assertThat(request.metadata())
                .containsEntry("order-id", "ORD-1001")
                .containsEntry("original-filename", "invoice-ORD-1001.pdf");
        // The validator read the first bytes; storage must still get the full content.
        assertThat(request.content().getInputStream().readAllBytes()).isEqualTo(PDF);

        assertThat(response).isEqualTo(new InvoiceUploadResponse(
                "ORD-1001", "invoices", "invoices/2026/11/ORD-1001.pdf", PDF.length, "etag-1"));
    }

    @Test
    void rejectsNonPdfContent() {
        assertThatThrownBy(() -> service.upload(upload("ORD-1", "fake.pdf", "not a pdf".getBytes())))
                .isInstanceOf(InvalidInvoiceException.class)
                .hasMessage("Invoice file must be a PDF");
        verifyNoInteractions(storage);
    }

    @Test
    void rejectsEmptyFile() {
        assertThatThrownBy(() -> service.upload(upload("ORD-1", "empty.pdf", new byte[0])))
                .isInstanceOf(InvalidInvoiceException.class)
                .hasMessage("Invoice file is empty");
        verifyNoInteractions(storage);
    }

    @Test
    void rejectsFileShorterThanPdfHeader() {
        assertThatThrownBy(() -> service.upload(upload("ORD-1", "short.pdf", "%PD".getBytes())))
                .isInstanceOf(InvalidInvoiceException.class);
        verifyNoInteractions(storage);
    }

    @ParameterizedTest
    @CsvSource(value = {"../etc", "a/b", "ORD 1", "''", "NULL"}, nullValues = "NULL")
    void rejectsUnsafeOrderIds(String orderId) {
        assertThatThrownBy(() -> service.upload(upload(orderId, "invoice.pdf", PDF)))
                .isInstanceOf(InvalidInvoiceException.class);
        verifyNoInteractions(storage);
    }

    @Test
    void rejectsOrderIdLongerThan64Characters() {
        assertThatThrownBy(() -> service.upload(upload("A".repeat(65), "invoice.pdf", PDF)))
                .isInstanceOf(InvalidInvoiceException.class);
        verifyNoInteractions(storage);
    }

    @Test
    void omitsFilenameMetadataWhenClientSentNone() {
        when(storage.store(any())).thenReturn(new StoredObject("invoices", "k", PDF.length, "e"));

        service.upload(upload("ORD-1", null, PDF));

        ArgumentCaptor<StorageRequest> captor = ArgumentCaptor.forClass(StorageRequest.class);
        verify(storage).store(captor.capture());
        assertThat(captor.getValue().metadata()).containsOnlyKeys("order-id");
    }

    @Test
    void propagatesStorageFailures() {
        when(storage.store(any())).thenThrow(new StorageException("down", new RuntimeException()));

        assertThatThrownBy(() -> service.upload(upload("ORD-1", "invoice.pdf", PDF)))
                .isInstanceOf(StorageException.class);
    }

    @ParameterizedTest
    @CsvSource(value = {
            "invoice.pdf,                 invoice.pdf",
            "C:\\Users\\me\\invoice.pdf,  invoice.pdf",
            "/tmp/x/invoice.pdf,          invoice.pdf",
            "facture-é.pdf,               facture-_.pdf",
            "'',                          NULL",
            "'   ',                       NULL",
            "dir/,                        NULL",
            "NULL,                        NULL"
    }, nullValues = "NULL")
    void sanitizesFilenameForMetadataHeaders(String input, String expected) {
        assertThat(DefaultInvoiceStorageService.sanitizeFilename(input)).isEqualTo(expected);
    }

    @Test
    void truncatesVeryLongFilenames() {
        assertThat(DefaultInvoiceStorageService.sanitizeFilename("a".repeat(300) + ".pdf")).hasSize(255);
    }

    private static InvoiceUpload upload(String orderId, String filename, byte[] bytes) {
        return new InvoiceUpload(orderId, filename, bytes.length, new ByteArrayResource(bytes));
    }
}
