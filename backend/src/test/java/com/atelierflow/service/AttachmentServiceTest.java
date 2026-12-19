package com.atelierflow.service;

import com.atelierflow.domain.Attachment;
import com.atelierflow.repository.AttachmentRepository;
import com.atelierflow.security.AtelierUserDetails;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AttachmentServiceTest {

    @TempDir
    Path temporaryDirectory;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void clientFileNameCannotInfluenceStoragePath() throws Exception {
        UUID workshopId = UUID.randomUUID();
        AtelierUserDetails principal = mock(AtelierUserDetails.class);
        when(principal.getWorkshopId()).thenReturn(workshopId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, "test", List.of())
        );

        AttachmentRepository repository = mock(AttachmentRepository.class);
        when(repository.saveAndFlush(any(Attachment.class))).thenAnswer(invocation -> invocation.getArgument(0));
        AttachmentService service = new AttachmentService(repository, new LocalAttachmentStorage(temporaryDirectory.toString()));
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0, 0, 0}
        );

        service.upload(file, "CUSTOMER", UUID.randomUUID(), "../../../../outside.png");

        var captor = org.mockito.ArgumentCaptor.forClass(Attachment.class);
        verify(repository).saveAndFlush(captor.capture());
        Path storedPath = Path.of(captor.getValue().getStoragePath()).toAbsolutePath().normalize();
        Path expectedWorkshopDirectory = temporaryDirectory.resolve(workshopId.toString()).toAbsolutePath().normalize();

        assertTrue(storedPath.startsWith(expectedWorkshopDirectory));
        assertTrue(storedPath.getFileName().toString().matches("[0-9a-fA-F-]{36}\\.jpg"));
        assertTrue(Files.exists(storedPath));
        assertFalse(Files.exists(temporaryDirectory.resolve("outside.png")));
    }

    @Test
    void rejectsControlCharactersInClientFileName() {
        UUID workshopId = UUID.randomUUID();
        AtelierUserDetails principal = mock(AtelierUserDetails.class);
        when(principal.getWorkshopId()).thenReturn(workshopId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, "test", List.of())
        );

        AttachmentRepository repository = mock(AttachmentRepository.class);
        AttachmentService service = new AttachmentService(repository, new LocalAttachmentStorage(temporaryDirectory.toString()));
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", "image/jpeg", new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0, 0, 0}
        );

        assertThrows(ResponseStatusException.class,
                () -> service.upload(file, "CUSTOMER", UUID.randomUUID(), "photo\nforged.jpg"));
        verifyNoInteractions(repository);
    }
    @Test
    void rejectsNonImageContentDisguisedAsJpeg() {
        UUID workshopId = UUID.randomUUID();
        AtelierUserDetails principal = mock(AtelierUserDetails.class);
        when(principal.getWorkshopId()).thenReturn(workshopId);
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, "test", List.of())
        );

        AttachmentRepository repository = mock(AttachmentRepository.class);
        AttachmentService service = new AttachmentService(repository, new LocalAttachmentStorage(temporaryDirectory.toString()));
        MockMultipartFile file = new MockMultipartFile(
                "file", "photo.jpg", "image/jpeg", "<script>alert(1)</script>".getBytes(java.nio.charset.StandardCharsets.UTF_8)
        );

        assertThrows(ResponseStatusException.class,
                () -> service.upload(file, "CUSTOMER", UUID.randomUUID(), "photo.jpg"));
        verifyNoInteractions(repository);
    }

}
