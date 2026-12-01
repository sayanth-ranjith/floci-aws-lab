package com.flocilab.orders.invoice;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * HTTP adapter for invoice uploads. It only translates the request into an
 * {@link InvoiceUpload}; all rules live in {@link InvoiceStorageService}.
 *
 * <pre>
 * curl -F "file=@invoice-ORD-1001.pdf" http://localhost:8080/orders/ORD-1001/invoice
 * </pre>
 */
@RestController
@RequestMapping("/orders/{orderId}/invoice")
class InvoiceController {

    private final InvoiceStorageService invoiceStorageService;

    InvoiceController(InvoiceStorageService invoiceStorageService) {
        this.invoiceStorageService = invoiceStorageService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    InvoiceUploadResponse upload(@PathVariable String orderId, @RequestPart("file") MultipartFile file) {
        // MultipartFile is an InputStreamSource whose stream can be reopened, as the service needs.
        return invoiceStorageService.upload(
                new InvoiceUpload(orderId, file.getOriginalFilename(), file.getSize(), file));
    }
}
