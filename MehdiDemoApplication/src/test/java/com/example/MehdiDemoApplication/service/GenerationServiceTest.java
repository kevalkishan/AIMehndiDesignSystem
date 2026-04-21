package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.dto.GenerateDesignRequest;
import com.example.MehdiDemoApplication.dto.GenerationResponse;
import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.GenerationRecord;
import com.example.MehdiDemoApplication.model.GuestWallet;
import com.example.MehdiDemoApplication.model.OwnerType;
import com.example.MehdiDemoApplication.model.Role;
import com.example.MehdiDemoApplication.repository.AppUserRepository;
import com.example.MehdiDemoApplication.repository.GenerationRecordRepository;
import com.example.MehdiDemoApplication.repository.GuestWalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.Optional;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GenerationServiceTest {

    @Mock
    private GuestWalletRepository guestWalletRepository;

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private GenerationRecordRepository generationRecordRepository;

    @Mock
    private AiImageService aiImageService;

    @Mock
    private ImageStorageService imageStorageService;

    @InjectMocks
    private GenerationService generationService;

    @BeforeEach
    void setUp() {
        lenient().when(imageStorageService.resolveImageUrl(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void generateForGuest_shouldThrowNotFound_whenWalletDoesNotExist() {
        when(guestWalletRepository.findByGuestId("missing-token")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> generationService.generateForGuest("missing-token", request())
        );

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals("Guest wallet not found", exception.getReason());
        verify(aiImageService, never()).generateImage(any(), any(), any(), any());
    }

    @Test
    void generateForGuest_shouldThrowBadRequest_whenCreditsAreInsufficient() {
        GuestWallet wallet = guestWallet(0);
        when(guestWalletRepository.findByGuestId("guest-token")).thenReturn(Optional.of(wallet));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> generationService.generateForGuest("guest-token", request())
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals("Insufficient guest credits", exception.getReason());
        verify(aiImageService, never()).generateImage(any(), any(), any(), any());
        verify(generationRecordRepository, never()).save(any(GenerationRecord.class));
    }

    @Test
    void generateForGuest_shouldDeductCreditAndPersistRecord_whenInputIsValid() {
        GuestWallet wallet = guestWallet(2);
        when(guestWalletRepository.findByGuestId("guest-token")).thenReturn(Optional.of(wallet));
        when(aiImageService.generateImage(
                eq("Intricate bridal mehndi"),
                eq("Bridal"),
                eq("Full Hands"),
                eq("Heavy")
        )).thenReturn("https://images.example.com/guest.png");
        when(imageStorageService.storeGeneratedImage(
                eq("https://images.example.com/guest.png"),
                eq(OwnerType.GUEST),
                eq(null),
                eq("guest-token")
        )).thenReturn("images/guest/stored-guest.png");
        when(imageStorageService.resolveImageUrl("images/guest/stored-guest.png"))
                .thenReturn("https://cdn.example.com/guest/stored-guest.png");
        when(generationRecordRepository.save(any(GenerationRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        GenerationResponse response = generationService.generateForGuest("guest-token", request());

        assertEquals(1, wallet.getCredits());
        verify(guestWalletRepository).save(wallet);

        ArgumentCaptor<GenerationRecord> recordCaptor = ArgumentCaptor.forClass(GenerationRecord.class);
        verify(generationRecordRepository).save(recordCaptor.capture());
        GenerationRecord savedRecord = recordCaptor.getValue();
        assertEquals(OwnerType.GUEST, savedRecord.getOwnerType());
        assertEquals("guest-token", savedRecord.getGuestToken());
        assertEquals("images/guest/stored-guest.png", savedRecord.getImageStorageKey());
        assertEquals("https://cdn.example.com/guest/stored-guest.png", response.imageUrl());
        assertEquals("Intricate bridal mehndi", response.prompt());
    }

    @Test
    void generateForUser_shouldThrowBadRequest_whenCreditsAreInsufficient() {
        AppUser user = user(Role.USER, 0);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> generationService.generateForUser(user, request())
        );

        assertEquals(HttpStatus.BAD_REQUEST.value(), exception.getStatusCode().value());
        assertEquals("Insufficient user credits", exception.getReason());
        verify(aiImageService, never()).generateImage(any(), any(), any(), any());
        verify(appUserRepository, never()).save(any(AppUser.class));
    }

    @Test
    void generateForUser_shouldDeductCreditAndPersistRecord_whenInputIsValid() {
        AppUser user = user(Role.USER, 3);
        ReflectionTestUtils.setField(user, "id", 42L);
        when(aiImageService.generateImage(
                eq("Intricate bridal mehndi"),
                eq("Bridal"),
                eq("Full Hands"),
                eq("Heavy")
        )).thenReturn("https://images.example.com/user.png");
        when(imageStorageService.storeGeneratedImage(
                eq("https://images.example.com/user.png"),
                eq(OwnerType.USER),
                eq(42L),
                eq(null)
        )).thenReturn("images/user/stored-user.png");
        when(imageStorageService.resolveImageUrl("images/user/stored-user.png"))
                .thenReturn("https://cdn.example.com/user/stored-user.png");
        when(generationRecordRepository.save(any(GenerationRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        GenerationResponse response = generationService.generateForUser(user, request());

        assertEquals(2, user.getCredits());
        verify(appUserRepository).save(user);

        ArgumentCaptor<GenerationRecord> recordCaptor = ArgumentCaptor.forClass(GenerationRecord.class);
        verify(generationRecordRepository).save(recordCaptor.capture());
        GenerationRecord savedRecord = recordCaptor.getValue();
        assertEquals(OwnerType.USER, savedRecord.getOwnerType());
        assertEquals(user, savedRecord.getUser());
        assertEquals("images/user/stored-user.png", savedRecord.getImageStorageKey());
        assertEquals("https://cdn.example.com/user/stored-user.png", response.imageUrl());
    }

    @Test
    void generateForAdmin_shouldThrowNotFound_whenAdminDoesNotExist() {
        when(appUserRepository.findFirstByRole(Role.ADMIN)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> generationService.generateForAdmin(request())
        );

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals("Admin user not found", exception.getReason());
        verify(aiImageService, never()).generateImage(any(), any(), any(), any());
    }

    @Test
    void generateForAdmin_shouldPersistAdminRecord_whenAdminExists() {
        AppUser admin = user(Role.ADMIN, 0);
        admin.setEmail("admin@mehdi.ai");
        ReflectionTestUtils.setField(admin, "id", 1L);
        when(appUserRepository.findFirstByRole(Role.ADMIN)).thenReturn(Optional.of(admin));
        when(aiImageService.generateImage(
                eq("Intricate bridal mehndi"),
                eq("Bridal"),
                eq("Full Hands"),
                eq("Heavy")
        )).thenReturn("https://images.example.com/admin.png");
        when(imageStorageService.storeGeneratedImage(
                eq("https://images.example.com/admin.png"),
                eq(OwnerType.ADMIN),
                eq(1L),
                eq(null)
        )).thenReturn("images/admin/stored-admin.png");
        when(imageStorageService.resolveImageUrl("images/admin/stored-admin.png"))
                .thenReturn("https://cdn.example.com/admin/stored-admin.png");
        when(generationRecordRepository.save(any(GenerationRecord.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        GenerationResponse response = generationService.generateForAdmin(request());

        ArgumentCaptor<GenerationRecord> recordCaptor = ArgumentCaptor.forClass(GenerationRecord.class);
        verify(generationRecordRepository).save(recordCaptor.capture());
        GenerationRecord savedRecord = recordCaptor.getValue();
        assertEquals(OwnerType.ADMIN, savedRecord.getOwnerType());
        assertEquals(admin, savedRecord.getUser());
        assertEquals("images/admin/stored-admin.png", savedRecord.getImageStorageKey());
        assertEquals("https://cdn.example.com/admin/stored-admin.png", response.imageUrl());
    }

    @Test
    void getGuestHistory_shouldMapRecordsToResponses() {
        GenerationRecord record = new GenerationRecord();
        record.setGuestToken("guest-token");
        record.setPrompt("Floral guest prompt");
        record.setStyle("Floral");
        record.setArea("Back Hand");
        record.setComplexity("Medium");
        record.setImageStorageKey("https://images.example.com/history-guest.png");

        when(generationRecordRepository.findByGuestTokenOrderByCreatedAtDesc("guest-token"))
                .thenReturn(List.of(record));

        List<GenerationResponse> result = generationService.getGuestHistory("guest-token");

        assertEquals(1, result.size());
        assertEquals("Floral guest prompt", result.getFirst().prompt());
        assertEquals("https://images.example.com/history-guest.png", result.getFirst().imageUrl());
    }

    @Test
    void getUserHistory_shouldMapRecordsToResponses() {
        AppUser user = user(Role.USER, 4);
        GenerationRecord record = new GenerationRecord();
        record.setUser(user);
        record.setPrompt("User prompt");
        record.setStyle("Bridal");
        record.setArea("Full Hands");
        record.setComplexity("Heavy");
        record.setImageStorageKey("https://images.example.com/history-user.png");
        when(generationRecordRepository.findByUserOrderByCreatedAtDesc(user)).thenReturn(List.of(record));

        List<GenerationResponse> result = generationService.getUserHistory(user);

        assertEquals(1, result.size());
        assertEquals("User prompt", result.getFirst().prompt());
        assertEquals("https://images.example.com/history-user.png", result.getFirst().imageUrl());
    }

    @Test
    void getAllHistory_shouldMapRepositoryResults() {
        GenerationRecord first = new GenerationRecord();
        first.setPrompt("Prompt 1");
        first.setStyle("Bridal");
        first.setArea("Feet");
        first.setComplexity("Simple");
        first.setImageStorageKey("https://images.example.com/history-1.png");
        GenerationRecord second = new GenerationRecord();
        second.setPrompt("Prompt 2");
        second.setStyle("Arabic");
        second.setArea("Back Hand");
        second.setComplexity("Heavy");
        second.setImageStorageKey("https://images.example.com/history-2.png");
        when(generationRecordRepository.findAll()).thenReturn(List.of(first, second));

        List<GenerationResponse> result = generationService.getAllHistory();

        assertEquals(2, result.size());
        assertEquals("Prompt 1", result.get(0).prompt());
        assertEquals("Prompt 2", result.get(1).prompt());
    }

    @Test
    void getAllRecords_shouldReturnRepositoryResults() {
        GenerationRecord first = new GenerationRecord();
        first.setPrompt("Prompt all 1");
        GenerationRecord second = new GenerationRecord();
        second.setPrompt("Prompt all 2");
        when(generationRecordRepository.findAll()).thenReturn(List.of(first, second));

        List<GenerationRecord> result = generationService.getAllRecords();

        assertEquals(2, result.size());
        assertEquals("Prompt all 1", result.get(0).getPrompt());
        assertEquals("Prompt all 2", result.get(1).getPrompt());
    }

    @Test
    void getRecordById_shouldReturnRecord_whenRecordExists() {
        GenerationRecord record = new GenerationRecord();
        record.setPrompt("Single record prompt");
        when(generationRecordRepository.findById(55L)).thenReturn(Optional.of(record));

        GenerationRecord result = generationService.getRecordById(55L);

        assertEquals("Single record prompt", result.getPrompt());
    }

    @Test
    void getRecordById_shouldThrowNotFound_whenRecordMissing() {
        when(generationRecordRepository.findById(404L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> generationService.getRecordById(404L)
        );

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals("Generation record not found", exception.getReason());
    }

    private GenerateDesignRequest request() {
        return new GenerateDesignRequest(
                "Intricate bridal mehndi",
                "Bridal",
                "Full Hands",
                "Heavy"
        );
    }

    private GuestWallet guestWallet(int credits) {
        GuestWallet wallet = new GuestWallet();
        wallet.setGuestId("guest-token");
        wallet.setCredits(credits);
        return wallet;
    }

    private AppUser user(Role role, int credits) {
        AppUser user = new AppUser();
        user.setRole(role);
        user.setCredits(credits);
        return user;
    }
}
