package com.flocilab.orders.invoice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.flocilab.orders.storage.StorageException;

@WebMvcTest(InvoiceController.class)
class InvoiceControllerTest {

    private static final byte[] PDF = "%PDF-1.4 test".getBytes();

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private InvoiceStorageService invoiceStorageService;

    @Test
    void uploadReturns201WithStoredLocation() throws Exception {
        when(invoiceStorageService.upload(any())).thenReturn(
                new InvoiceUploadResponse("ORD-1", "invoices", "invoices/2026/12/ORD-1.pdf", PDF.length, "abc"));

        mockMvc.perform(multipart("/orders/ORD-1/invoice").file(pdfPart()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderId").value("ORD-1"))
                .andExpect(jsonPath("$.bucket").value("invoices"))
                .andExpect(jsonPath("$.key").value("invoices/2026/12/ORD-1.pdf"))
                .andExpect(jsonPath("$.size").value(PDF.length))
                .andExpect(jsonPath("$.eTag").value("abc"));

        ArgumentCaptor<InvoiceUpload> captor = ArgumentCaptor.forClass(InvoiceUpload.class);
        verify(invoiceStorageService).upload(captor.capture());
        InvoiceUpload upload = captor.getValue();
        assertThat(upload.orderId()).isEqualTo("ORD-1");
        assertThat(upload.originalFilename()).isEqualTo("invoice.pdf");
        assertThat(upload.size()).isEqualTo(PDF.length);
        assertThat(upload.content().getInputStream().readAllBytes()).isEqualTo(PDF);
    }

    @Test
    void invalidInvoiceReturns400() throws Exception {
        when(invoiceStorageService.upload(any()))
                .thenThrow(new InvalidInvoiceException("Invoice file must be a PDF"));

        mockMvc.perform(multipart("/orders/ORD-1/invoice").file(pdfPart()))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Invalid invoice"))
                .andExpect(jsonPath("$.detail").value("Invoice file must be a PDF"));
    }

    @Test
    void storageFailureReturns502WithoutLeakingDetails() throws Exception {
        when(invoiceStorageService.upload(any()))
                .thenThrow(new StorageException("bucket 'secret-bucket' unreachable", new RuntimeException()));

        mockMvc.perform(multipart("/orders/ORD-1/invoice").file(pdfPart()))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.title").value("Storage unavailable"))
                .andExpect(jsonPath("$.detail").value("The file could not be stored. Please try again later."));
    }

    @Test
    void missingFilePartReturns400() throws Exception {
        mockMvc.perform(multipart("/orders/ORD-1/invoice")
                        .file(new MockMultipartFile("other", "x.pdf", "application/pdf", PDF)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(invoiceStorageService);
    }

    private static MockMultipartFile pdfPart() {
        return new MockMultipartFile("file", "invoice.pdf", "application/pdf", PDF);
    }
}
