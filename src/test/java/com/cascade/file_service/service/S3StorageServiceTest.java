package com.cascade.file_service.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.io.ByteArrayInputStream;
import java.net.URL;
import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class S3StorageServiceTest {

    @Mock
    private S3Client s3Client;

    @Mock
    private S3Presigner s3Presigner;

    @Mock
    private PresignedGetObjectRequest presignedGetObjectRequest;

    private S3StorageService s3StorageService;

    private static final String BUCKET = "cascade-test-bucket";


    @BeforeEach
    void setUp() {
        s3StorageService = new S3StorageService(
                s3Client,
                s3Presigner
        );

        ReflectionTestUtils.setField(
                s3StorageService,
                "bucket",
                BUCKET
        );

        ReflectionTestUtils.setField(
                s3StorageService,
                "downloadUrlExpirationMinutes",
                5L
        );
    }


    // -----------------------------------------
    // upload()
    // -----------------------------------------

    @Test
    void shouldUploadObjectToS3() {

        // Arrange
        String objectKey = "users/1/files/test-key";
        String contentType = "application/pdf";
        byte[] content = "test content".getBytes();
        long contentLength = content.length;

        ByteArrayInputStream inputStream =
                new ByteArrayInputStream(content);

        ArgumentCaptor<PutObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(PutObjectRequest.class);


        // Act
        s3StorageService.upload(
                objectKey,
                inputStream,
                contentLength,
                contentType
        );


        // Assert
        verify(s3Client).putObject(
                requestCaptor.capture(),
                any(RequestBody.class)
        );

        PutObjectRequest request = requestCaptor.getValue();

        assertEquals(BUCKET, request.bucket());
        assertEquals(objectKey, request.key());
        assertEquals(contentType, request.contentType());
    }


    // -----------------------------------------
    // generateDownloadUrl()
    // -----------------------------------------

    @Test
    void shouldGeneratePresignedDownloadUrl() throws Exception {

        // Arrange
        String objectKey = "users/1/files/test-key";
        String originalFilename = "test-file.pdf";
        String expectedUrl = "https://example.com/presigned-download";

        URL url = new URL(expectedUrl);

        when(s3Presigner.presignGetObject(
                any(GetObjectPresignRequest.class)
        )).thenReturn(presignedGetObjectRequest);

        when(presignedGetObjectRequest.url())
                .thenReturn(url);


        // Act
        String result = s3StorageService.generateDownloadUrl(
                objectKey,
                originalFilename
        );


        // Assert
        assertEquals(expectedUrl, result);

        verify(s3Presigner).presignGetObject(
                any(GetObjectPresignRequest.class)
        );
    }


    @Test
    void shouldUseCorrectBucketKeyFilenameAndExpirationForPresignedUrl()
            throws Exception {

        // Arrange
        String objectKey = "users/1/files/test-key";
        String originalFilename = "report.pdf";

        when(s3Presigner.presignGetObject(
                any(GetObjectPresignRequest.class)
        )).thenReturn(presignedGetObjectRequest);

        when(presignedGetObjectRequest.url())
                .thenReturn(new URL("https://example.com/download"));


        ArgumentCaptor<GetObjectPresignRequest> presignCaptor =
                ArgumentCaptor.forClass(
                        GetObjectPresignRequest.class
                );


        // Act
        s3StorageService.generateDownloadUrl(
                objectKey,
                originalFilename
        );


        // Assert
        verify(s3Presigner).presignGetObject(
                presignCaptor.capture()
        );

        GetObjectPresignRequest presignRequest =
                presignCaptor.getValue();

        assertEquals(
                Duration.ofMinutes(5),
                presignRequest.signatureDuration()
        );

        assertEquals(
                BUCKET,
                presignRequest.getObjectRequest().bucket()
        );

        assertEquals(
                objectKey,
                presignRequest.getObjectRequest().key()
        );

        assertEquals(
                "attachment; filename=\"report.pdf\"",
                presignRequest.getObjectRequest()
                        .responseContentDisposition()
        );
    }


    // -----------------------------------------
    // getDownloadUrlExpirationSeconds()
    // -----------------------------------------

    @Test
    void shouldReturnDownloadUrlExpirationInSeconds() {

        // Act
        long result =
                s3StorageService.getDownloadUrlExpirationSeconds();


        // Assert
        assertEquals(300L, result);
    }


    // -----------------------------------------
    // delete()
    // -----------------------------------------

    @Test
    void shouldDeleteObjectFromS3() {

        // Arrange
        String objectKey = "users/1/files/test-key";

        ArgumentCaptor<DeleteObjectRequest> requestCaptor =
                ArgumentCaptor.forClass(DeleteObjectRequest.class);


        // Act
        s3StorageService.delete(objectKey);


        // Assert
        verify(s3Client).deleteObject(
                requestCaptor.capture()
        );

        DeleteObjectRequest request = requestCaptor.getValue();

        assertEquals(BUCKET, request.bucket());
        assertEquals(objectKey, request.key());
    }
}