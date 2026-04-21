package com.example.MehdiDemoApplication.service;

import com.example.MehdiDemoApplication.dto.AuthRequest;
import com.example.MehdiDemoApplication.dto.AuthResponse;
import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.Role;
import com.example.MehdiDemoApplication.model.SessionToken;
import com.example.MehdiDemoApplication.repository.AppUserRepository;
import com.example.MehdiDemoApplication.repository.GenerationRecordRepository;
import com.example.MehdiDemoApplication.repository.PaymentOrderRepository;
import com.example.MehdiDemoApplication.repository.SessionTokenRepository;
import com.example.MehdiDemoApplication.security.JwtUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private AppUserRepository appUserRepository;

    @Mock
    private SessionTokenRepository sessionTokenRepository;

    @Mock
    private PaymentOrderRepository paymentOrderRepository;

    @Mock
    private GenerationRecordRepository generationRecordRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    @Test
    void register_shouldThrowConflict_whenEmailAlreadyExists() {
        when(appUserRepository.findByEmailIgnoreCase("user@mehdi.ai"))
                .thenReturn(Optional.of(new AppUser()));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.register(new AuthRequest("user@mehdi.ai", "password123"))
        );

        assertEquals(HttpStatus.CONFLICT.value(), exception.getStatusCode().value());
        assertEquals("Email already registered", exception.getReason());
        verify(appUserRepository, never()).save(any(AppUser.class));
        verify(sessionTokenRepository, never()).save(any(SessionToken.class));
    }

    @Test
    void register_shouldNormalizeEmailAndReturnJwt_whenRequestIsValid() {
        when(appUserRepository.findByEmailIgnoreCase("user@mehdi.ai"))
                .thenReturn(Optional.empty());
        when(passwordEncoder.encode("password123")).thenReturn("hashed");
        when(jwtUtil.generateToken("user@mehdi.ai", Role.USER)).thenReturn("jwt-token");

        AuthResponse response = authService.register(new AuthRequest("  USER@MEHDI.AI ", "password123"));

        ArgumentCaptor<AppUser> userCaptor = ArgumentCaptor.forClass(AppUser.class);
        verify(appUserRepository).save(userCaptor.capture());
        AppUser savedUser = userCaptor.getValue();
        assertEquals("user@mehdi.ai", savedUser.getEmail());
        assertEquals("hashed", savedUser.getPasswordHash());
        assertEquals(Role.USER, savedUser.getRole());
        assertEquals(0, savedUser.getCredits());

        assertEquals("jwt-token", response.token());
        assertEquals("user@mehdi.ai", response.email());
        assertEquals("USER", response.role());
        assertEquals(0, response.credits());
        verify(appUserRepository).findByEmailIgnoreCase("user@mehdi.ai");
        verify(sessionTokenRepository, never()).save(any(SessionToken.class));
    }

    @Test
    void login_shouldThrowUnauthorized_whenUserNotFound() {
        when(appUserRepository.findByEmailIgnoreCase("missing@mehdi.ai"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(new AuthRequest("missing@mehdi.ai", "password123"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED.value(), exception.getStatusCode().value());
        assertEquals("Invalid credentials", exception.getReason());
        verify(sessionTokenRepository, never()).save(any(SessionToken.class));
    }

    @Test
    void login_shouldThrowUnauthorized_whenPasswordDoesNotMatch() {
        AppUser user = new AppUser();
        user.setEmail("user@mehdi.ai");
        user.setPasswordHash("stored-hash");
        when(appUserRepository.findByEmailIgnoreCase("user@mehdi.ai")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "stored-hash")).thenReturn(false);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.login(new AuthRequest("user@mehdi.ai", "wrong-password"))
        );

        assertEquals(HttpStatus.UNAUTHORIZED.value(), exception.getStatusCode().value());
        assertEquals("Invalid credentials", exception.getReason());
        verify(sessionTokenRepository, never()).save(any(SessionToken.class));
    }

    @Test
    void login_shouldReturnAuthResponse_whenCredentialsAreValid() {
        AppUser user = new AppUser();
        user.setEmail("user@mehdi.ai");
        user.setPasswordHash("stored-hash");
        user.setRole(Role.ADMIN);
        user.setCredits(50);

        when(appUserRepository.findByEmailIgnoreCase("user@mehdi.ai")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "stored-hash")).thenReturn(true);
        when(sessionTokenRepository.save(any(SessionToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = authService.login(new AuthRequest("user@mehdi.ai", "password123"));

        assertNotNull(response.token());
        assertEquals("user@mehdi.ai", response.email());
        assertEquals("ADMIN", response.role());
        assertEquals(50, response.credits());
    }

    @Test
    void login_shouldTrimAndNormalizeEmailBeforeLookup() {
        AppUser user = new AppUser();
        user.setEmail("user@mehdi.ai");
        user.setPasswordHash("stored-hash");
        user.setRole(Role.USER);
        user.setCredits(1);

        when(appUserRepository.findByEmailIgnoreCase("user@mehdi.ai")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("password123", "stored-hash")).thenReturn(true);
        when(sessionTokenRepository.save(any(SessionToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AuthResponse response = authService.login(new AuthRequest("  USER@MEHDI.AI  ", "password123"));

        verify(appUserRepository).findByEmailIgnoreCase("user@mehdi.ai");
        assertEquals("user@mehdi.ai", response.email());
    }

    @Test
    void requireUser_shouldThrowUnauthorized_whenTokenIsBlank() {
        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.requireUser("   ")
        );

        assertEquals(HttpStatus.UNAUTHORIZED.value(), exception.getStatusCode().value());
        assertEquals("Missing auth token", exception.getReason());
    }

    @Test
    void requireUser_shouldThrowUnauthorized_whenSessionExpired() {
        SessionToken token = new SessionToken();
        token.setToken("token123");
        token.setExpiresAt(LocalDateTime.now().minusMinutes(1));
        token.setUser(new AppUser());
        when(sessionTokenRepository.findByToken("token123")).thenReturn(Optional.of(token));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.requireUser("token123")
        );

        assertEquals(HttpStatus.UNAUTHORIZED.value(), exception.getStatusCode().value());
        assertEquals("Session expired", exception.getReason());
    }

    @Test
    void requireUser_shouldThrowUnauthorized_whenTokenIsInvalid() {
        when(sessionTokenRepository.findByToken("unknown-token")).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.requireUser("unknown-token")
        );

        assertEquals(HttpStatus.UNAUTHORIZED.value(), exception.getStatusCode().value());
        assertEquals("Invalid auth token", exception.getReason());
    }

    @Test
    void requireUser_shouldTrimTokenBeforeLookup() {
        AppUser user = new AppUser();
        user.setEmail("user@mehdi.ai");
        SessionToken token = new SessionToken();
        token.setToken("token123");
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().plusHours(1));
        when(sessionTokenRepository.findByToken("token123")).thenReturn(Optional.of(token));

        AppUser result = authService.requireUser("  token123  ");

        verify(sessionTokenRepository).findByToken("token123");
        assertEquals("user@mehdi.ai", result.getEmail());
    }

    @Test
    void requireAdmin_shouldReturnUser_whenSessionBelongsToAdmin() {
        AppUser admin = new AppUser();
        admin.setRole(Role.ADMIN);
        SessionToken token = new SessionToken();
        token.setUser(admin);
        token.setExpiresAt(LocalDateTime.now().plusDays(5));
        when(sessionTokenRepository.findByToken(eq("admin-token"))).thenReturn(Optional.of(token));

        AppUser result = authService.requireAdmin("admin-token");

        assertEquals(Role.ADMIN, result.getRole());
    }

    @Test
    void requireAdmin_shouldThrowForbidden_whenUserIsNotAdmin() {
        AppUser user = new AppUser();
        user.setRole(Role.USER);
        SessionToken token = new SessionToken();
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().plusDays(5));
        when(sessionTokenRepository.findByToken("user-token")).thenReturn(Optional.of(token));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.requireAdmin("user-token")
        );

        assertEquals(HttpStatus.FORBIDDEN.value(), exception.getStatusCode().value());
        assertEquals("Admin access required", exception.getReason());
    }

    @Test
    void requireAuthenticatedUser_shouldReturnUser_whenEmailExists() {
        AppUser user = new AppUser();
        user.setEmail("user@mehdi.ai");
        user.setRole(Role.USER);
        when(appUserRepository.findByEmailIgnoreCase("user@mehdi.ai")).thenReturn(Optional.of(user));

        AppUser result = authService.requireAuthenticatedUser(" USER@mehdi.ai ");

        assertEquals("user@mehdi.ai", result.getEmail());
    }

    @Test
    void requireAuthenticatedAdmin_shouldThrowForbidden_whenRoleIsNotAdmin() {
        AppUser user = new AppUser();
        user.setEmail("user@mehdi.ai");
        user.setRole(Role.USER);
        when(appUserRepository.findByEmailIgnoreCase("user@mehdi.ai")).thenReturn(Optional.of(user));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.requireAuthenticatedAdmin("user@mehdi.ai")
        );

        assertEquals(HttpStatus.FORBIDDEN.value(), exception.getStatusCode().value());
        assertEquals("Admin access required", exception.getReason());
    }

    @Test
    void getAllUsers_shouldReturnRepositoryResults() {
        AppUser first = new AppUser();
        first.setEmail("first@mehdi.ai");
        AppUser second = new AppUser();
        second.setEmail("second@mehdi.ai");
        when(appUserRepository.findAll()).thenReturn(List.of(first, second));

        List<AppUser> users = authService.getAllUsers();

        assertEquals(2, users.size());
        assertEquals("first@mehdi.ai", users.getFirst().getEmail());
        verify(appUserRepository).findAll();
    }

    @Test
    void getUserById_shouldReturnUser_whenUserExists() {
        AppUser user = new AppUser();
        user.setEmail("single@mehdi.ai");
        when(appUserRepository.findById(10L)).thenReturn(Optional.of(user));

        AppUser result = authService.getUserById(10L);

        assertEquals("single@mehdi.ai", result.getEmail());
    }

    @Test
    void getUserById_shouldThrowNotFound_whenUserDoesNotExist() {
        when(appUserRepository.findById(999L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.getUserById(999L)
        );

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals("User not found", exception.getReason());
    }

    @Test
    void deleteUserById_shouldDeleteUserAndAssociatedReferences_whenUserExists() {
        AppUser user = new AppUser();
        user.setEmail("delete@mehdi.ai");
        when(appUserRepository.findById(5L)).thenReturn(Optional.of(user));
        when(paymentOrderRepository.clearUserReference(5L)).thenReturn(2);
        when(generationRecordRepository.clearUserReference(5L)).thenReturn(3);

        authService.deleteUserById(5L);

        verify(appUserRepository).findById(5L);
        verify(paymentOrderRepository).clearUserReference(5L);
        verify(generationRecordRepository).clearUserReference(5L);
        verify(sessionTokenRepository).deleteByUserId(5L);
        verify(appUserRepository).delete(user);
    }

    @Test
    void deleteUserById_shouldThrowNotFound_whenUserDoesNotExist() {
        when(appUserRepository.findById(404L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> authService.deleteUserById(404L)
        );

        assertEquals(HttpStatus.NOT_FOUND.value(), exception.getStatusCode().value());
        assertEquals("User not found", exception.getReason());
        verify(paymentOrderRepository, never()).clearUserReference(any());
        verify(generationRecordRepository, never()).clearUserReference(any());
        verify(sessionTokenRepository, never()).deleteByUserId(any());
        verify(appUserRepository, never()).delete(any(AppUser.class));
    }
}
