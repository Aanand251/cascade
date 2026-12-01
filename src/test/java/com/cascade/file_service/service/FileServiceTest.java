package com.cascade.file_service.service;

import com.cascade.file_service.dto.FileResponse;
import com.cascade.file_service.entity.File;
import com.cascade.file_service.entity.FileStatus;
import com.cascade.file_service.exception.ResourceNotFoundException;
import com.cascade.file_service.repository.FileRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FileServiceTest {

    @Mock
    private FileRepository fileRepository;

    @InjectMocks
    private FileService fileService;


    // -----------------------------------------
    // getActiveFilesForOwner()
    // -----------------------------------------

    @Test
    void shouldReturnActiveFilesForOwner() {

        // Arrange
        Long ownerId = 1L;

        File file1 = File.builder()
                .id(1L)
                .status(FileStatus.ACTIVE)
                .build();

        File file2 = File.builder()
                .id(2L)
                .status(FileStatus.ACTIVE)
                .build();

        List<File> expectedFiles = List.of(file1, file2);

        when(fileRepository.findAllByOwnerIdAndStatusOrderByCreatedAtDesc(
                ownerId,
                FileStatus.ACTIVE
        )).thenReturn(expectedFiles);


        // Act
        List<File> result = fileService.getActiveFilesForOwner(ownerId);


        // Assert
        assertEquals(2, result.size());
        assertEquals(expectedFiles, result);

        verify(fileRepository)
                .findAllByOwnerIdAndStatusOrderByCreatedAtDesc(
                        ownerId,
                        FileStatus.ACTIVE
                );
    }


    @Test
    void shouldReturnEmptyListWhenOwnerHasNoActiveFiles() {

        // Arrange
        Long ownerId = 1L;

        when(fileRepository.findAllByOwnerIdAndStatusOrderByCreatedAtDesc(
                ownerId,
                FileStatus.ACTIVE
        )).thenReturn(List.of());


        // Act
        List<File> result = fileService.getActiveFilesForOwner(ownerId);


        // Assert
        assertNotNull(result);
        assertTrue(result.isEmpty());

        verify(fileRepository)
                .findAllByOwnerIdAndStatusOrderByCreatedAtDesc(
                        ownerId,
                        FileStatus.ACTIVE
                );
    }


    // -----------------------------------------
    // existsForOwner()
    // -----------------------------------------

    @Test
    void shouldReturnTrueWhenFileExistsForOwner() {

        // Arrange
        Long fileId = 10L;
        Long ownerId = 1L;

        when(fileRepository.existsByIdAndOwnerId(fileId, ownerId))
                .thenReturn(true);


        // Act
        boolean result = fileService.existsForOwner(fileId, ownerId);


        // Assert
        assertTrue(result);

        verify(fileRepository)
                .existsByIdAndOwnerId(fileId, ownerId);
    }


    @Test
    void shouldReturnFalseWhenFileDoesNotExistForOwner() {

        // Arrange
        Long fileId = 10L;
        Long ownerId = 1L;

        when(fileRepository.existsByIdAndOwnerId(fileId, ownerId))
                .thenReturn(false);


        // Act
        boolean result = fileService.existsForOwner(fileId, ownerId);


        // Assert
        assertFalse(result);

        verify(fileRepository)
                .existsByIdAndOwnerId(fileId, ownerId);
    }


    // -----------------------------------------
    // getActiveFileForOwner()
    // -----------------------------------------

    @Test
    void shouldReturnActiveFileForOwner() {

        // Arrange
        Long fileId = 10L;
        Long ownerId = 1L;

        File file = File.builder()
                .id(fileId)
                .status(FileStatus.ACTIVE)
                .build();

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.of(file));


        // Act
        File result = fileService.getActiveFileForOwner(fileId, ownerId);


        // Assert
        assertNotNull(result);
        assertEquals(file, result);
        assertEquals(FileStatus.ACTIVE, result.getStatus());

        verify(fileRepository)
                .findByIdAndOwnerId(fileId, ownerId);
    }


    @Test
    void shouldThrowExceptionWhenFileDoesNotExistForOwner() {

        // Arrange
        Long fileId = 10L;
        Long ownerId = 1L;

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.empty());


        // Act + Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> fileService.getActiveFileForOwner(fileId, ownerId)
        );
    }


    @Test
    void shouldThrowExceptionWhenFileIsNotActive() {

        // Arrange
        Long fileId = 10L;
        Long ownerId = 1L;

        File file = File.builder()
                .id(fileId)
                .status(FileStatus.DELETED)
                .build();

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.of(file));


        // Act + Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> fileService.getActiveFileForOwner(fileId, ownerId)
        );
    }


    // -----------------------------------------
    // getFileResponseForOwner()
    // -----------------------------------------

    @Test
    void shouldReturnFileResponseForActiveFile() {

        // Arrange
        Long fileId = 10L;
        Long ownerId = 1L;

        File file = File.builder()
                .id(fileId)
                .status(FileStatus.ACTIVE)
                .build();

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.of(file));


        // Act
        FileResponse result =
                fileService.getFileResponseForOwner(fileId, ownerId);


        // Assert
        assertNotNull(result);

        verify(fileRepository)
                .findByIdAndOwnerId(fileId, ownerId);
    }


    @Test
    void shouldThrowExceptionWhenGeneratingResponseForInactiveFile() {

        // Arrange
        Long fileId = 10L;
        Long ownerId = 1L;

        File file = File.builder()
                .id(fileId)
                .status(FileStatus.DELETING)
                .build();

        when(fileRepository.findByIdAndOwnerId(fileId, ownerId))
                .thenReturn(Optional.of(file));


        // Act + Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> fileService.getFileResponseForOwner(fileId, ownerId)
        );
    }
}