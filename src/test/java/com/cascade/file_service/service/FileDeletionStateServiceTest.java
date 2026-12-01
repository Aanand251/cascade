package com.cascade.file_service.service;

import com.cascade.file_service.entity.File;
import com.cascade.file_service.entity.FileStatus;
import com.cascade.file_service.exception.ResourceNotFoundException;
import com.cascade.file_service.repository.FileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileDeletionStateServiceTest {

    @Mock
    private FileRepository fileRepository;

    @InjectMocks
    private FileDeletionStateService fileDeletionStateService;


    // -----------------------------------------
    // beginDeletion()
    // -----------------------------------------

    @Test
    void shouldMoveActiveFileToDeletingState() {

        // Arrange
        Long fileId = 1L;
        Long ownerId = 10L;
        String objectKey = "users/10/files/test-key";

        File file = File.builder()
                .id(fileId)
                .objectKey(objectKey)
                .status(FileStatus.ACTIVE)
                .build();

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.of(file));

        // Act
        String result = fileDeletionStateService.beginDeletion(
                fileId, ownerId
        );

        // Assert
        assertEquals(objectKey, result);
        assertEquals(FileStatus.DELETING, file.getStatus());

        verify(fileRepository)
                .saveAndFlush(file);
    }


    @Test
    void shouldAllowRetryWhenFileIsAlreadyDeleting() {

        // Arrange
        Long fileId = 1L;
        Long ownerId = 10L;
        String objectKey = "users/10/files/test-key";

        File file = File.builder()
                .id(fileId)
                .objectKey(objectKey)
                .status(FileStatus.DELETING)
                .build();

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.of(file));

        // Act
        String result = fileDeletionStateService.beginDeletion(
                fileId, ownerId
        );

        // Assert
        assertEquals(objectKey, result);
        assertEquals(FileStatus.DELETING, file.getStatus());

        // It should not redundantly save the already-DELETING file
        verify(fileRepository, never())
                .saveAndFlush(any(File.class));
    }


    @Test
    void shouldThrowExceptionWhenFileDoesNotExist() {

        // Arrange
        Long fileId = 1L;
        Long ownerId = 10L;

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.empty());

        // Act + Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> fileDeletionStateService.beginDeletion(
                        fileId, ownerId
                )
        );

        verify(fileRepository, never())
                .saveAndFlush(any(File.class));
    }


    @Test
    void shouldRejectFileThatIsAlreadyDeleted() {

        // Arrange
        Long fileId = 1L;
        Long ownerId = 10L;

        File file = File.builder()
                .id(fileId)
                .objectKey("users/10/files/test-key")
                .status(FileStatus.DELETED)
                .build();

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.of(file));

        // Act + Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> fileDeletionStateService.beginDeletion(
                        fileId, ownerId
                )
        );

        verify(fileRepository, never())
                .saveAndFlush(any(File.class));
    }


    // -----------------------------------------
    // completeDeletion()
    // -----------------------------------------

    @Test
    void shouldMoveDeletingFileToDeletedState() {

        // Arrange
        Long fileId = 1L;
        Long ownerId = 10L;

        File file = File.builder()
                .id(fileId)
                .objectKey("users/10/files/test-key")
                .status(FileStatus.DELETING)
                .build();

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.of(file));

        // Act
        fileDeletionStateService.completeDeletion(fileId, ownerId);

        // Assert
        assertEquals(FileStatus.DELETED, file.getStatus());

        verify(fileRepository)
                .save(file);
    }


    @Test
    void shouldThrowExceptionWhenCompletingDeletionForMissingFile() {

        // Arrange
        Long fileId = 1L;
        Long ownerId = 10L;

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.empty());

        // Act + Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> fileDeletionStateService.completeDeletion(
                        fileId, ownerId
                )
        );

        verify(fileRepository, never())
                .save(any(File.class));
    }


    @Test
    void shouldRejectCompletionWhenFileIsNotDeleting() {

        // Arrange
        Long fileId = 1L;
        Long ownerId = 10L;

        File file = File.builder()
                .id(fileId)
                .objectKey("users/10/files/test-key")
                .status(FileStatus.ACTIVE)
                .build();

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.of(file));

        // Act + Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> fileDeletionStateService.completeDeletion(
                        fileId, ownerId
                )
        );

        // Status must remain unchanged
        assertEquals(FileStatus.ACTIVE, file.getStatus());

        verify(fileRepository, never())
                .save(any(File.class));
    }
}