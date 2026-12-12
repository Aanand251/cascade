
package com.cascade.file_service.controller;

import com.cascade.file_service.dto.FileDownloadResponse;
import com.cascade.file_service.entity.File;
import com.cascade.file_service.entity.FileStatus;
import com.cascade.file_service.entity.User;
import com.cascade.file_service.security.AuthenticatedUser;
import com.cascade.file_service.service.FileDownloadService;
import com.cascade.file_service.service.FileLifecycleService;
import com.cascade.file_service.service.FileService;
import com.cascade.file_service.service.FileUploadService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.List;

import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class FileControllerTest {

    @Mock
    private FileUploadService fileUploadService;

    @Mock
    private FileDownloadService fileDownloadService;

    @Mock
    private FileService fileService;

    @Mock
    private FileLifecycleService fileLifecycleService;

    @InjectMocks
    private FileController fileController;

    private MockMvc mockMvc;
    private Authentication authentication;
    private File file;

    private final Long userId = 1L;
    private final Long fileId = 10L;

    @BeforeEach
    void setUp() {

        mockMvc = MockMvcBuilders
                .standaloneSetup(fileController)
                .build();

        Jwt jwt = Jwt.withTokenValue("test-token")
                .header("alg", "none")
                .subject("1")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        authentication = new UsernamePasswordAuthenticationToken(
                jwt, null, List.of()
        );

        file = File.builder()
                .id(fileId)
                .owner(User.builder().id(userId).build())
                .originalFilename("test.pdf")
                .objectKey("files/test.pdf")
                .contentType("application/pdf")
                .sizeBytes(1024L)
                .status(FileStatus.ACTIVE)
                .createdAt(OffsetDateTime.now())
                .updatedAt(OffsetDateTime.now())
                .build();
    }

    // ---------------- UPLOAD ----------------

    @Test
    void shouldUploadFileSuccessfully() throws Exception {

        MockMultipartFile multipartFile =
                new MockMultipartFile(
                        "file",
                        "test.pdf",
                        "application/pdf",
                        "test content".getBytes()
                );

        when(fileUploadService.upload(eq(userId), any()))
                .thenReturn(file);

        mockMvc.perform(multipart("/api/files")
                        .file(multipartFile)
                        .principal(authentication))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(fileId))
                .andExpect(jsonPath("$.originalFilename")
                        .value("test.pdf"))
                .andExpect(jsonPath("$.contentType")
                        .value("application/pdf"))
                .andExpect(jsonPath("$.sizeBytes").value(1024))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(fileUploadService).upload(eq(userId), any());
    }

    // ---------------- DOWNLOAD ----------------

    @Test
    void shouldDownloadFileSuccessfully() throws Exception {

        FileDownloadResponse response =
                new FileDownloadResponse(
                        "https://example.com/download/test.pdf",
                        900L
                );

        when(fileDownloadService.generateDownloadUrl(fileId, userId))
                .thenReturn(response);

        mockMvc.perform(get("/api/files/{fileId}/download", fileId)
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.downloadUrl")
                        .value("https://example.com/download/test.pdf"))
                .andExpect(jsonPath("$.expiresIn").value(900));

        verify(fileDownloadService)
                .generateDownloadUrl(fileId, userId);
    }

    // ---------------- LIST FILES ----------------

    @Test
    void shouldReturnMyFilesSuccessfully() throws Exception {

        when(fileService.getActiveFilesForOwner(userId))
                .thenReturn(List.of(file));

        mockMvc.perform(get("/api/files")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(fileId))
                .andExpect(jsonPath("$[0].originalFilename")
                        .value("test.pdf"));

        verify(fileService).getActiveFilesForOwner(userId);
    }

    @Test
    void shouldReturnEmptyListWhenNoFilesExist() throws Exception {

        when(fileService.getActiveFilesForOwner(userId))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/files")
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(fileService).getActiveFilesForOwner(userId);
    }

    // ---------------- GET FILE ----------------

    @Test
    void shouldReturnFileDetailsSuccessfully() throws Exception {

        when(fileService.getFileResponseForOwner(fileId, userId))
                .thenReturn(com.cascade.file_service.dto.FileResponse.from(file));

        mockMvc.perform(get("/api/files/{fileId}", fileId)
                        .principal(authentication))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(fileId))
                .andExpect(jsonPath("$.originalFilename")
                        .value("test.pdf"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(fileService).getFileResponseForOwner(fileId, userId);
    }

    // ---------------- DELETE FILE ----------------

    @Test
    void shouldDeleteFileSuccessfully() throws Exception {

        mockMvc.perform(delete("/api/files/{fileId}", fileId)
                        .principal(authentication))
                .andExpect(status().isNoContent());

        verify(fileLifecycleService).deleteFile(fileId, userId);
    }
}
