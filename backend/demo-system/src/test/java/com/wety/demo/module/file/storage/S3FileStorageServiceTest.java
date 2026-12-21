package com.wety.demo.module.file.storage;

import com.wety.demo.common.exception.CustomException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * {@link S3FileStorageService} 单元测试。
 */
@ExtendWith(MockitoExtension.class)
class S3FileStorageServiceTest {

    @Mock
    private S3Client s3Client;

    private S3FileStorageService storageService;

    @BeforeEach
    void setUp() {
        S3Properties props = new S3Properties();
        props.setBucket("demo-bucket");
        props.setEndpoint("http://127.0.0.1:9000");
        storageService = new S3FileStorageService(props, s3Client);
    }

    @Test
    void storeLoadAndDelete_shouldInvokeS3ClientProperly() throws Exception {
        byte[] content = "hello s3".getBytes(StandardCharsets.UTF_8);
        MockMultipartFile file = new MockMultipartFile("file", "note.txt", "text/plain", content);

        String storedPath = storageService.store(file, "261217/note.txt");
        assertEquals("s3://demo-bucket/261217/note.txt", storedPath);

        ArgumentCaptor<PutObjectRequest> putCaptor = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3Client).putObject(putCaptor.capture(), any(RequestBody.class));
        assertEquals("demo-bucket", putCaptor.getValue().bucket());
        assertEquals("261217/note.txt", putCaptor.getValue().key());

        ResponseInputStream<GetObjectResponse> responseStream = new ResponseInputStream<>(
                GetObjectResponse.builder().build(),
                AbortableInputStream.create(new ByteArrayInputStream(content))
        );
        when(s3Client.getObject(any(GetObjectRequest.class))).thenReturn(responseStream);
        try (InputStream loaded = storageService.loadAsStream("261217/note.txt")) {
            assertEquals("hello s3", new String(loaded.readAllBytes(), StandardCharsets.UTF_8));
        }

        assertTrue(storageService.delete("261217/note.txt"));
        verify(s3Client).deleteObject(any(DeleteObjectRequest.class));
    }

    @Test
    void shouldRejectTraversalAndTranslateNoSuchKey() {
        assertThrows(CustomException.class, () -> storageService.normalizeSafeObjectKey("../secret.txt"));
        assertThrows(CustomException.class, () -> storageService.normalizeSafeObjectKey("a/../../b.txt"));

        when(s3Client.getObject(any(GetObjectRequest.class))).thenThrow(NoSuchKeyException.builder().message("missing").build());
        CustomException ex = assertThrows(CustomException.class, () -> storageService.loadAsStream("261217/missing.txt"));
        assertEquals(404, ex.getCode());
    }
}
