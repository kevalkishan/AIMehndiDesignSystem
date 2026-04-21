package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.Utility.StringUtil;
import com.example.MehdiDemoApplication.dto.AuthRequest;
import com.example.MehdiDemoApplication.dto.AuthResponse;
import com.example.MehdiDemoApplication.dto.GuestSessionResponse;
import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.Role;
import com.example.MehdiDemoApplication.model.SessionToken;
import com.example.MehdiDemoApplication.repository.AppUserRepository;
import com.example.MehdiDemoApplication.repository.GenerationRecordRepository;
import com.example.MehdiDemoApplication.repository.PaymentOrderRepository;
import com.example.MehdiDemoApplication.repository.SessionTokenRepository;
import com.example.MehdiDemoApplication.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.Date;
import java.util.List;
import java.util.UUID;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AppUserRepository appUserRepository;
    private final SessionTokenRepository sessionTokenRepository;
    private final PaymentOrderRepository paymentOrderRepository;
    private final GenerationRecordRepository generationRecordRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    public AuthService(AppUserRepository appUserRepository,
                       SessionTokenRepository sessionTokenRepository,
                       PaymentOrderRepository paymentOrderRepository,
                       GenerationRecordRepository generationRecordRepository,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil) {
        this.appUserRepository = appUserRepository;
        this.sessionTokenRepository = sessionTokenRepository;
        this.paymentOrderRepository = paymentOrderRepository;
        this.generationRecordRepository = generationRecordRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public GuestSessionResponse createGuestToken() {
        String guestId = StringUtil.createUUID();
        String token = jwtUtil.generateToken(guestId, Role.GUEST);
        Date expiryDate = jwtUtil.getTokenExpiration(token);
        return new GuestSessionResponse(
                token,
                guestId,
                Role.GUEST.name(),
                expiryDate
        );
    }

    @Transactional
    public AuthResponse register(AuthRequest request) {
        String normalizedEmail = StringUtil.normalizeEmail(request.email());
        log.info("Register requested for email={}", normalizedEmail);
        appUserRepository.findByEmailIgnoreCase(normalizedEmail).ifPresent(existing -> {
            log.warn("Register rejected for email={} because it already exists", normalizedEmail);
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        });

        AppUser user = new AppUser();
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(Role.USER);
        user.setCredits(0);
        appUserRepository.save(user);
        log.info("User registered successfully email={} role={}", user.getEmail(), user.getRole());

        String token = jwtUtil.generateToken(normalizedEmail, user.getRole());
        return toAuthResponse(token, user);
    }

    @Transactional
    public AuthResponse loginViaJWTAuthMechanism(AuthRequest request) {
        String normalizedEmail = StringUtil.normalizeEmail(request.email());
        AppUser user = appUserRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> {
                    log.warn("Login failed for email={} because user was not found", normalizedEmail);
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
                });

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Login failed for email={} because password did not match", request.email());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        log.info("Login successful for userId={} email={}", user.getId(), user.getEmail());

        String token = jwtUtil.generateToken(normalizedEmail, user.getRole());

        return toAuthResponse(token, user);

    }

    @Transactional
    public AuthResponse login(AuthRequest request) {
        String normalizedEmail = StringUtil.normalizeEmail(request.email());
        log.info("Login requested for email={}", normalizedEmail);
        AppUser user = appUserRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> {
                    log.warn("Login failed for email={} because user was not found", normalizedEmail);
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
                });

        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            log.warn("Login failed for email={} because password did not match", request.email());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        log.info("Login successful for userId={} email={}", user.getId(), user.getEmail());
        SessionToken sessionToken = createSession(user);
        return toAuthResponse(sessionToken);
    }

    @Transactional(readOnly = true)
    public AppUser requireUser(String token) {
        if (token == null || token.isBlank()) {
            log.warn("Auth token missing");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing auth token");
        }
        String normalizedToken = token.trim();
        SessionToken sessionToken = sessionTokenRepository.findByToken(normalizedToken)
                .orElseThrow(() -> {
                    log.warn("Invalid auth token received token={}", maskToken(normalizedToken));
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid auth token");
                });
        if (sessionToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            log.warn("Expired auth token received token={} userId={}", maskToken(normalizedToken), sessionToken.getUser().getId());
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Session expired");
        }
        log.debug("Authenticated userId={} via token={}", sessionToken.getUser().getId(), maskToken(normalizedToken));
        return sessionToken.getUser();
    }

    @Transactional(readOnly = true)
    public AppUser requireAdmin(String token) {
        AppUser user = requireUser(token);
        if (user.getRole() != Role.ADMIN) {
            log.warn("Admin access denied for userId={} role={}", user.getId(), user.getRole());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
        log.debug("Admin authorization granted for userId={}", user.getId());
        return user;
    }

    @Transactional(readOnly = true)
    public AppUser requireAuthenticatedUser(String email) {
        if (email == null || email.isBlank()) {
            log.warn("JWT subject missing for user authentication");
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing authenticated user");
        }

        String normalizedEmail = StringUtil.normalizeEmail(email);
        AppUser user = appUserRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> {
                    log.warn("Authenticated user not found for email={}", normalizedEmail);
                    return new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authenticated user not found");
                });

        if (user.getRole() == Role.GUEST) {
            log.warn("Guest token attempted to access user resource email={}", normalizedEmail);
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "User access required");
        }

        return user;
    }

    @Transactional(readOnly = true)
    public AppUser requireAuthenticatedAdmin(String email) {
        AppUser user = requireAuthenticatedUser(email);
        if (user.getRole() != Role.ADMIN) {
            log.warn("Admin access denied for userId={} role={}", user.getId(), user.getRole());
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Admin access required");
        }
        return user;
    }

    @Transactional(readOnly = true)
    public List<AppUser> getAllUsers() {
        List<AppUser> users = appUserRepository.findAll();
        log.info("Fetched all users count={}", users.size());
        return users;
    }

    @Transactional(readOnly = true)
    public AppUser getUserById(Long userId) {
        return appUserRepository.findById(userId)
                .orElseThrow(() -> {
                    log.warn("User lookup failed because userId={} was not found", userId);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
                });
    }

    @Transactional
    public void deleteUserById(Long userId) {
        AppUser user = appUserRepository.findById(userId)
                .orElseThrow(() -> {
                    log.warn("User delete failed because userId={} was not found", userId);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found");
                });

        int paymentLinksCleared = paymentOrderRepository.clearUserReference(userId);
        int generationLinksCleared = generationRecordRepository.clearUserReference(userId);
        sessionTokenRepository.deleteByUserId(userId);
        appUserRepository.delete(user);

        log.info("User deleted userId={} email={} paymentLinksCleared={} generationLinksCleared={}",
                userId, user.getEmail(), paymentLinksCleared, generationLinksCleared);
    }

    private SessionToken createSession(AppUser user) {
        SessionToken sessionToken = new SessionToken();
        sessionToken.setToken(UUID.randomUUID().toString().replace("-", ""));
        sessionToken.setUser(user);
        sessionToken.setExpiresAt(LocalDateTime.now().plusDays(30));
        SessionToken savedToken = sessionTokenRepository.save(sessionToken);
        log.debug("Session created for userId={} token={} expiresAt={}",
                user.getId(), maskToken(savedToken.getToken()), savedToken.getExpiresAt());
        return savedToken;
    }

    private AuthResponse toAuthResponse(SessionToken sessionToken) {
        AppUser user = sessionToken.getUser();
        return new AuthResponse(
                sessionToken.getToken(),
                user.getId(),
                user.getEmail(),
                user.getRole().name(),
                user.getCredits()
        );
    }

    private AuthResponse toAuthResponse(String token, AppUser user) {

        return new AuthResponse(
                token,
                user.getId(),
                user.getEmail(),
                user.getRole().name(),
                user.getCredits()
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
