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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class GenerationService {

    private static final Logger log = LoggerFactory.getLogger(GenerationService.class);

    private final GuestWalletRepository guestWalletRepository;
    private final AppUserRepository appUserRepository;
    private final GenerationRecordRepository generationRecordRepository;
    private final AiImageService aiImageService;
    private final ImageStorageService imageStorageService;

    public GenerationService(GuestWalletRepository guestWalletRepository,
                             AppUserRepository appUserRepository,
                             GenerationRecordRepository generationRecordRepository,
                             AiImageService aiImageService,
                             ImageStorageService imageStorageService) {
        this.guestWalletRepository = guestWalletRepository;
        this.appUserRepository = appUserRepository;
        this.generationRecordRepository = generationRecordRepository;
        this.aiImageService = aiImageService;
        this.imageStorageService = imageStorageService;
    }

    @Transactional
    public GenerationResponse generateForGuest(String guestId, GenerateDesignRequest request) {
        log.info("Guest generation requested guestToken={} style={} area={} complexity={}",
                maskToken(guestId), request.style(), request.area(), request.complexity());
        GuestWallet wallet = guestWalletRepository.findByGuestId(guestId)
                .orElseThrow(() -> {
                    log.warn("Guest generation failed because wallet was not found for guestToken={}", maskToken(guestId));
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Guest wallet not found");
                });
        if (wallet.getCredits() < 1) {
            log.warn("Guest generation failed due to insufficient credits guestToken={} credits={}",
                    maskToken(guestId), wallet.getCredits());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient guest credits");
        }
        wallet.setCredits(wallet.getCredits() - 1);
        guestWalletRepository.save(wallet);

        String providerImageUrl = aiImageService.generateImage(request.prompt(), request.style(), request.area(), request.complexity());
        String storedImageReference = imageStorageService.storeGeneratedImage(providerImageUrl, OwnerType.GUEST, null, guestId);
        GenerationRecord record = new GenerationRecord();
        record.setOwnerType(OwnerType.GUEST);
        record.setGuestToken(guestId);
        fillRequestFields(record, request, storedImageReference);
        generationRecordRepository.save(record);
        log.info("Guest generation succeeded guestToken={} remainingCredits={} storedImageRef={}",
                maskToken(guestId), wallet.getCredits(), storedImageReference);
        return toResponse(record);
    }

    @Transactional
    public GenerationResponse generateForUser(AppUser user, GenerateDesignRequest request) {
        log.info("User generation requested userId={} style={} area={} complexity={}",
                user.getId(), request.style(), request.area(), request.complexity());
        if (user.getCredits() < 1) {
            log.warn("User generation failed due to insufficient credits userId={} credits={}", user.getId(), user.getCredits());
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Insufficient user credits");
        }
        user.setCredits(user.getCredits() - 1);
        appUserRepository.save(user);

        String providerImageUrl = aiImageService.generateImage(request.prompt(), request.style(), request.area(), request.complexity());
        String storedImageReference = imageStorageService.storeGeneratedImage(providerImageUrl, OwnerType.USER, user.getId(), null);
        GenerationRecord record = new GenerationRecord();
        record.setOwnerType(OwnerType.USER);
        record.setUser(user);
        fillRequestFields(record, request, storedImageReference);
        generationRecordRepository.save(record);
        log.info("User generation succeeded userId={} remainingCredits={} storedImageRef={}",
                user.getId(), user.getCredits(), storedImageReference);
        return toResponse(record);
    }

    @Transactional
    public GenerationResponse generateForAdmin(GenerateDesignRequest request) {
        AppUser admin = appUserRepository.findFirstByRole(Role.ADMIN)
                .orElseThrow(() -> {
                    log.error("Admin generation failed because admin user record is missing");
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Admin user not found");
                });
        return generateForAdmin(admin, request);
    }

    @Transactional
    public GenerationResponse generateForAdmin(AppUser admin, GenerateDesignRequest request) {
        log.info("Admin generation requested style={} area={} complexity={}",
                request.style(), request.area(), request.complexity());
        String providerImageUrl = aiImageService.generateImage(request.prompt(), request.style(), request.area(), request.complexity());
        String storedImageReference = imageStorageService.storeGeneratedImage(providerImageUrl, OwnerType.ADMIN, admin.getId(), null);
        GenerationRecord record = new GenerationRecord();
        record.setOwnerType(OwnerType.ADMIN);
        record.setUser(admin);
        fillRequestFields(record, request, storedImageReference);
        generationRecordRepository.save(record);
        log.info("Admin generation succeeded adminUserId={} storedImageRef={}", admin.getId(), storedImageReference);
        return toResponse(record);
    }

    @Transactional(readOnly = true)
    public List<GenerationResponse> getGuestHistory(String guestToken) {
        List<GenerationResponse> history = generationRecordRepository.findByGuestTokenOrderByCreatedAtDesc(guestToken)
                .stream()
                .map(this::toResponse)
                .toList();
        log.info("Guest history fetched guestToken={} count={}", maskToken(guestToken), history.size());
        return history;
    }
    //TODO USE CACHE
    @Transactional(readOnly = true)
    public List<GenerationResponse> getUserHistory(AppUser user) {
        List<GenerationResponse> history = generationRecordRepository.findByUserOrderByCreatedAtDesc(user)
                .stream()
                .map(this::toResponse)
                .toList();
        log.info("User history fetched userId={} count={}", user.getId(), history.size());
        return history;
    }
    //TODO CACHE
    @Transactional(readOnly = true)
    public List<GenerationResponse> getAllHistory() {
        List<GenerationResponse> history = generationRecordRepository.findAll()
                .stream()
                .map(this::toResponse)
                .toList();
        log.info("Admin history fetched count={}", history.size());
        return history;
    }

    @Transactional(readOnly = true)
    public List<GenerationRecord> getAllRecords() {
        List<GenerationRecord> records = generationRecordRepository.findAll();
        log.info("Admin generation records fetched count={}", records.size());
        return records;
    }

    @Transactional(readOnly = true)
    public GenerationRecord getRecordById(Long recordId) {
        return generationRecordRepository.findById(recordId)
                .orElseThrow(() -> {
                    log.warn("Generation record lookup failed for id={}", recordId);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Generation record not found");
                });
    }

    public String resolveImageUrl(String storedImageReference) {
        return imageStorageService.resolveImageUrl(storedImageReference);
    }

    private void fillRequestFields(GenerationRecord record, GenerateDesignRequest request, String imageStorageKey) {
        record.setPrompt(request.prompt());
        record.setStyle(request.style());
        record.setArea(request.area());
        record.setComplexity(request.complexity());
        record.setImageStorageKey(imageStorageKey);
    }

    private GenerationResponse toResponse(GenerationRecord record) {
        return new GenerationResponse(
                record.getId(),
                record.getPrompt(),
                record.getStyle(),
                record.getArea(),
                record.getComplexity(),
                imageStorageService.resolveImageUrl(record.getImageStorageKey()),
                record.getCreatedAt()
        );
    }

    private String maskToken(String token) {
        if (token == null || token.isBlank()) {
            return "empty";
        }
        String clean = token.trim();
        if (clean.length() <= 8) {
            return clean;
        }
        return clean.substring(0, 8) + "...";
    }
}
