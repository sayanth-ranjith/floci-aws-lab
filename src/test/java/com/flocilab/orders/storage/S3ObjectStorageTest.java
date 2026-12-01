package com.flocilab.orders.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.InputStreamSource;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Exception;

class S3ObjectStorageTest {

    private static final byte[] BYTES = "%PDF-1.4 data".getBytes();

    private final S3Client s3Client = mock(S3Client.class);
    private final S3ObjectStorage storage = new S3ObjectStorage(s3Client, "invoices");

    @Test
    void putsObjectAndReturnsUnquotedETag() throws IOException {
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().eTag("\"0fbb\"").build());

        StoredObject stored = storage.store(request(new ByteArrayResource(BYTES)));

        ArgumentCaptor<PutObjectRequest> requestCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        ArgumentCaptor<RequestBody> bodyCaptor = ArgumentCaptor.forClass(RequestBody.class);
        verify(s3Client).putObject(requestCaptor.capture(), bodyCaptor.capture());

        PutObjectRequest put = requestCaptor.getValue();
        assertThat(put.bucket()).isEqualTo("invoices");
        assertThat(put.key()).isEqualTo("invoices/2026/11/ORD-1.pdf");
        assertThat(put.contentType()).isEqualTo("application/pdf");
        assertThat(put.metadata()).containsEntry("order-id", "ORD-1");
        assertThat(bodyCaptor.getValue().optionalContentLength()).contains((long) BYTES.length);

        assertThat(stored).isEqualTo(new StoredObject("invoices", "invoices/2026/11/ORD-1.pdf", BYTES.length, "0fbb"));
    }

    @Test
    void wrapsSdkErrorsInStorageException() {
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(S3Exception.builder().message("Access Denied").statusCode(403).build());

        assertThatThrownBy(() -> storage.store(request(new ByteArrayResource(BYTES))))
                .isInstanceOf(StorageException.class)
                .hasCauseInstanceOf(S3Exception.class);
    }

    @Test
    void wrapsUnreadableContentInStorageException() {
        InputStreamSource broken = () -> {
            throw new IOException("disk gone");
        };

        assertThatThrownBy(() -> storage.store(request(broken)))
                .isInstanceOf(StorageException.class)
                .hasCauseInstanceOf(IOException.class);
    }

    @Test
    void closesTheContentStream() throws IOException {
        when(s3Client.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().eTag("\"e\"").build());
        TrackingStream stream = new TrackingStream(BYTES);

        storage.store(request(() -> stream));

        assertThat(stream.closed).isTrue();
    }

    private static StorageRequest request(InputStreamSource content) {
        return new StorageRequest("invoices/2026/11/ORD-1.pdf", "application/pdf", BYTES.length,
                Map.of("order-id", "ORD-1"), content);
    }

    private static final class TrackingStream extends java.io.ByteArrayInputStream {
        private boolean closed;

        TrackingStream(byte[] bytes) {
            super(bytes);
        }

        @Override
        public void close() throws IOException {
            closed = true;
            super.close();
        }
    }
}
