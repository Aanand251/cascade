package com.cascade.file_service.service;

import com.cascade.file_service.entity.File;
import com.cascade.file_service.entity.FileStatus;
import com.cascade.file_service.entity.User;
import com.cascade.file_service.repository.FileRepository;
import com.cascade.file_service.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileUploadServiceTest {

    @Mock
    private FileRepository fileRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private S3StorageService s3StorageService;

    @Mock
    private MultipartFile multipartFile;

    @InjectMocks
    private FileUploadService fileUploadService;

    private User user;

    @BeforeEach
    void setUp() {
        // Inject @Value fields manually because this is a unit test
        org.springframework.test.util.ReflectionTestUtils.setField(
                fileUploadService, "maxFileSize", 5_000_000L
        );

        org.springframework.test.util.ReflectionTestUtils.setField(
                fileUploadService, "allowedContentTypes",
                "application/pdf, image/png, image/jpeg"
        );

        user = User.builder()
                .id(1L)
                .build();
    }


    // --------------------------------------------------
    // SUCCESS CASE
    // --------------------------------------------------

    @Test
    void shouldUploadFileSuccessfully() throws IOException {

        // Arrange
        Long userId = 1L;
        byte[] fileContent = "test file content".getBytes();
        String contentType = "application/pdf";
        String originalFilename = "test.pdf";

        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn((long) fileContent.length);
        when(multipartFile.getContentType()).thenReturn(contentType);
        when(multipartFile.getOriginalFilename()).thenReturn(originalFilename);
        when(multipartFile.getInputStream())
                .thenReturn(new java.io.ByteArrayInputStream(fileContent));

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        when(fileRepository.save(any(File.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        File uploadedFile = fileUploadService.upload(userId, multipartFile);

        // Assert
        assertNotNull(uploadedFile);
        assertEquals(user, uploadedFile.getOwner());
        assertEquals(originalFilename, uploadedFile.getOriginalFilename());
        assertEquals(contentType, uploadedFile.getContentType());
        assertEquals((long) fileContent.length, uploadedFile.getSizeBytes());
        assertEquals(FileStatus.ACTIVE, uploadedFile.getStatus());

        assertNotNull(uploadedFile.getObjectKey());
        assertTrue(uploadedFile.getObjectKey().startsWith(
                "users/" + userId + "/files/"
        ));

        verify(userRepository).findById(userId);
        verify(s3StorageService).upload(
                anyString(),
                any(java.io.InputStream.class),
                eq((long) fileContent.length),
                eq(contentType)
        );
        verify(fileRepository).save(any(File.class));
    }


    // --------------------------------------------------
    // VALIDATION CASES
    // --------------------------------------------------

    @Test
    void shouldRejectNullFile() {

        // Act + Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> fileUploadService.upload(1L, null)
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(s3StorageService);
        verifyNoInteractions(fileRepository);
    }


    @Test
    void shouldRejectEmptyFile() {

        // Arrange
        when(multipartFile.isEmpty()).thenReturn(true);

        // Act + Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> fileUploadService.upload(1L, multipartFile)
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(s3StorageService);
        verifyNoInteractions(fileRepository);
    }


    @Test
    void shouldRejectFileExceedingMaximumSize() {

        // Arrange
        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn(5_000_001L);

        // Act + Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> fileUploadService.upload(1L, multipartFile)
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(s3StorageService);
        verifyNoInteractions(fileRepository);
    }


    @Test
    void shouldRejectUnsupportedContentType() {

        // Arrange
        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn(100L);
        when(multipartFile.getContentType())
                .thenReturn("application/x-executable");

        // Act + Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> fileUploadService.upload(1L, multipartFile)
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(s3StorageService);
        verifyNoInteractions(fileRepository);
    }


    @Test
    void shouldRejectNullContentType() {

        // Arrange
        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn(100L);
        when(multipartFile.getContentType()).thenReturn(null);

        // Act + Assert
        assertThrows(
                IllegalArgumentException.class,
                () -> fileUploadService.upload(1L, multipartFile)
        );

        verifyNoInteractions(userRepository);
        verifyNoInteractions(s3StorageService);
        verifyNoInteractions(fileRepository);
    }


    // --------------------------------------------------
    // USER CASES
    // --------------------------------------------------

    @Test
    void shouldThrowExceptionWhenUserDoesNotExist() throws IOException {

        // Arrange
        Long userId = 99L;
        byte[] fileContent = "test content".getBytes();

        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn((long) fileContent.length);
        when(multipartFile.getContentType()).thenReturn("application/pdf");

        when(userRepository.findById(userId))
                .thenReturn(Optional.empty());

        // Act + Assert
        IllegalArgumentException exception = assertThrows(
                IllegalArgumentException.class,
                () -> fileUploadService.upload(userId, multipartFile)
        );

        assertEquals("User not found", exception.getMessage());

        verify(userRepository).findById(userId);
        verifyNoInteractions(s3StorageService);
        verify(fileRepository, never()).save(any(File.class));
    }


    // --------------------------------------------------
    // S3 FAILURE CASE
    // --------------------------------------------------

    @Test
    void shouldNotSaveMetadataWhenS3UploadFails() throws IOException {

        // Arrange
        Long userId = 1L;
        byte[] fileContent = "test content".getBytes();
        String contentType = "application/pdf";

        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn((long) fileContent.length);
        when(multipartFile.getContentType()).thenReturn(contentType);
        when(multipartFile.getOriginalFilename()).thenReturn("test.pdf");
        when(multipartFile.getInputStream())
                .thenReturn(new java.io.ByteArrayInputStream(fileContent));

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        doThrow(new RuntimeException("S3 upload failed"))
                .when(s3StorageService)
                .upload(
                        anyString(),
                        any(java.io.InputStream.class),
                        anyLong(),
                        anyString()
                );

        // Act + Assert
        assertThrows(
                RuntimeException.class,
                () -> fileUploadService.upload(userId, multipartFile)
        );

        verify(s3StorageService).upload(
                anyString(),
                any(java.io.InputStream.class),
                anyLong(),
                eq(contentType)
        );

        verify(fileRepository, never()).save(any(File.class));
    }


    // --------------------------------------------------
    // INPUT STREAM FAILURE
    // --------------------------------------------------

    @Test
    void shouldThrowIllegalStateExceptionWhenInputStreamFails() throws IOException {

        // Arrange
        Long userId = 1L;

        when(multipartFile.isEmpty()).thenReturn(false);
        when(multipartFile.getSize()).thenReturn(100L);
        when(multipartFile.getContentType()).thenReturn("application/pdf");
        when(multipartFile.getOriginalFilename()).thenReturn("test.pdf");
        when(multipartFile.getInputStream())
                .thenThrow(new IOException("Input stream failed"));

        when(userRepository.findById(userId))
                .thenReturn(Optional.of(user));

        // Act + Assert
        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> fileUploadService.upload(userId, multipartFile)
        );

        assertEquals(
                "Failed to read uploaded file",
                exception.getMessage()
        );

        verify(fileRepository, never()).save(any(File.class));
    }
}