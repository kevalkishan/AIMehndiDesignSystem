package com.example.MehdiDemoApplication.controller;

import com.example.MehdiDemoApplication.dto.GenerateDesignRequest;
import com.example.MehdiDemoApplication.dto.GenerationResponse;
import com.example.MehdiDemoApplication.dto.PlanResponse;
import com.example.MehdiDemoApplication.dto.UpdatePlanRequest;
import com.example.MehdiDemoApplication.model.AppUser;
import com.example.MehdiDemoApplication.model.GenerationRecord;
import com.example.MehdiDemoApplication.model.OwnerType;
import com.example.MehdiDemoApplication.RateLimiter.RateLimitingFilter;
import com.example.MehdiDemoApplication.security.JwtFilter;
import com.example.MehdiDemoApplication.service.AuthService;
import com.example.MehdiDemoApplication.service.GenerationService;
import com.example.MehdiDemoApplication.service.PaymentService;
import com.example.MehdiDemoApplication.service.PlanService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminController.class)
@AutoConfigureMockMvc(addFilters = false)
@Import(ApiExceptionHandler.class)
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthService authService;

    @MockitoBean
    private PlanService planService;

    @MockitoBean
    private PaymentService paymentService;

    @MockitoBean
    private GenerationService generationService;

    @MockitoBean
    private JwtFilter jwtFilter;

    @MockitoBean
    private RateLimitingFilter rateLimitingFilter;

    @Test
    void plans_shouldReturnPlans_withoutToken() throws Exception {
        when(planService.getAllPlans()).thenReturn(List.of(
                new PlanResponse("TIER1", "Monthly 20 Images", "SUBSCRIPTION", 20, new BigDecimal("149.00"), true)
        ));

        mockMvc.perform(get("/api/admin/plans"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("TIER1"))
                .andExpect(jsonPath("$[0].displayName").value("Monthly 20 Images"))
                .andExpect(jsonPath("$[0].active").value(true));

        verify(authService, never()).requireAdmin(anyString());
        verify(planService).getAllPlans();
    }

    @Test
    void users_shouldReturnUsers_whenTokenIsValid() throws Exception {
        AppUser first = user(1L, "first@mehdi.ai", 10);
        AppUser second = user(2L, "second@mehdi.ai", 5);

        when(authService.getAllUsers()).thenReturn(List.of(first, second));

        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].email").value("first@mehdi.ai"))
                .andExpect(jsonPath("$[0].role").value("USER"))
                .andExpect(jsonPath("$[0].credits").value(10))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].email").value("second@mehdi.ai"));

        verify(authService, never()).requireAdmin(anyString());
    }

    @Test
    void userById_shouldReturnUser_whenTokenAndIdAreValid() throws Exception {
        AppUser user = user(7L, "detail@mehdi.ai", 21);

        when(authService.getUserById(7L)).thenReturn(user);

        mockMvc.perform(get("/api/admin/users/7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(7))
                .andExpect(jsonPath("$.email").value("detail@mehdi.ai"))
                .andExpect(jsonPath("$.role").value("USER"))
                .andExpect(jsonPath("$.credits").value(21));

        verify(authService, never()).requireAdmin(anyString());
    }

    @Test
    void userById_shouldReturn404_whenUserDoesNotExist() throws Exception {
        when(authService.getUserById(77L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        mockMvc.perform(get("/api/admin/users/77"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User not found"));

        verify(authService, never()).requireAdmin(anyString());
    }

    @Test
    void deleteUserById_shouldReturn204_whenUserExists() throws Exception {
        doNothing().when(authService).deleteUserById(7L);

        mockMvc.perform(delete("/api/admin/users/7"))
                .andExpect(status().isNoContent());

        verify(authService).deleteUserById(7L);
        verify(authService, never()).requireAdmin(anyString());
    }

    @Test
    void deleteUserById_shouldReturn404_whenUserDoesNotExist() throws Exception {
        doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"))
                .when(authService).deleteUserById(77L);

        mockMvc.perform(delete("/api/admin/users/77"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("User not found"));

        verify(authService).deleteUserById(77L);
        verify(authService, never()).requireAdmin(anyString());
    }

    @Test
    void generationRecords_shouldReturnRecords_withoutToken() throws Exception {
        AppUser user = user(11L, "gen-user@mehdi.ai", 4);
        GenerationRecord record = new GenerationRecord();
        org.springframework.test.util.ReflectionTestUtils.setField(record, "id", 101L);
        record.setOwnerType(OwnerType.USER);
        record.setUser(user);
        record.setPrompt("Floral bridal pattern");
        record.setStyle("Bridal");
        record.setArea("Full Hands");
        record.setComplexity("Heavy");
        record.setImageStorageKey("images/user/2026/03/user-11-rec-101.png");

        when(generationService.getAllRecords()).thenReturn(List.of(record));

        mockMvc.perform(get("/api/admin/generation-records"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(101))
                .andExpect(jsonPath("$[0].ownerType").value("USER"))
                .andExpect(jsonPath("$[0].userId").value(11))
                .andExpect(jsonPath("$[0].userEmail").value("gen-user@mehdi.ai"))
                .andExpect(jsonPath("$[0].prompt").value("Floral bridal pattern"))
                .andExpect(jsonPath("$[0].imageStorageKey").value("images/user/2026/03/user-11-rec-101.png"));

        verify(authService, never()).requireAdmin(anyString());
    }

    @Test
    void generationRecordById_shouldReturnRecord_whenIdExists() throws Exception {
        AppUser user = user(12L, "one@mehdi.ai", 2);
        GenerationRecord record = new GenerationRecord();
        org.springframework.test.util.ReflectionTestUtils.setField(record, "id", 222L);
        record.setOwnerType(OwnerType.USER);
        record.setUser(user);
        record.setPrompt("Arabic pattern");
        record.setStyle("Arabic");
        record.setArea("Back Hand");
        record.setComplexity("Medium");
        record.setImageStorageKey("images/user/2026/03/user-12-rec-222.png");

        when(generationService.getRecordById(222L)).thenReturn(record);

        mockMvc.perform(get("/api/admin/generation-records/222"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(222))
                .andExpect(jsonPath("$.ownerType").value("USER"))
                .andExpect(jsonPath("$.userEmail").value("one@mehdi.ai"))
                .andExpect(jsonPath("$.style").value("Arabic"))
                .andExpect(jsonPath("$.imageStorageKey").value("images/user/2026/03/user-12-rec-222.png"));

        verify(authService, never()).requireAdmin(anyString());
    }

    @Test
    void generationRecordById_shouldReturn404_whenRecordMissing() throws Exception {
        when(generationService.getRecordById(999L))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "Generation record not found"));

        mockMvc.perform(get("/api/admin/generation-records/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Generation record not found"));

        verify(authService, never()).requireAdmin(anyString());
    }

    @Test
    void updatePlan_shouldReturn200_whenRequestIsValid() throws Exception {
        when(planService.updatePlan(eq("TIER1"), any(UpdatePlanRequest.class)))
                .thenReturn(new PlanResponse(
                        "TIER1", "Updated Plan", "SUBSCRIPTION", 30, new BigDecimal("199.00"), true
                ));

        mockMvc.perform(put("/api/admin/plans/TIER1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "displayName": "Updated Plan",
                                  "creditsPerCycle": 30,
                                  "priceInr": 199.00,
                                  "active": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("TIER1"))
                .andExpect(jsonPath("$.displayName").value("Updated Plan"))
                .andExpect(jsonPath("$.creditsPerCycle").value(30))
                .andExpect(jsonPath("$.active").value(true));

        verify(authService, never()).requireAdmin(anyString());
    }

    @Test
    void updatePlan_shouldReturn400_whenCreditsAreInvalid() throws Exception {
        mockMvc.perform(put("/api/admin/plans/TIER1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "creditsPerCycle": 0,
                                  "priceInr": 199.00,
                                  "active": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"));

        verify(authService, never()).requireAdmin(anyString());
        verify(planService, never()).updatePlan(eq("TIER1"), any(UpdatePlanRequest.class));
    }

    @Test
    void generateForAdmin_shouldReturn200_withoutAuthHeader_currentBehavior() throws Exception {
        AppUser admin = user(99L, "admin@mehdi.ai", 999);
        admin.setRole(com.example.MehdiDemoApplication.model.Role.ADMIN);
        when(authService.requireAuthenticatedAdmin("admin@mehdi.ai")).thenReturn(admin);
        when(generationService.generateForAdmin(eq(admin), any(GenerateDesignRequest.class)))
                .thenReturn(new GenerationResponse(
                        10L,
                        "Bridal floral prompt",
                        "Bridal",
                        "Full Hands",
                        "Heavy",
                        "https://images.example.com/admin.png",
                        LocalDateTime.of(2026, 2, 1, 10, 30)
                ));

        mockMvc.perform(post("/api/admin/generate")
                        .principal(new UsernamePasswordAuthenticationToken("admin@mehdi.ai", null))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "prompt": "Bridal floral prompt",
                                  "style": "Bridal",
                                  "area": "Full Hands",
                                  "complexity": "Heavy"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.imageUrl").value("https://images.example.com/admin.png"));

        verify(authService).requireAuthenticatedAdmin("admin@mehdi.ai");
    }

    private AppUser user(Long id, String email, int credits) {
        AppUser user = new AppUser();
        ReflectionTestUtils.setField(user, "id", id);
        user.setEmail(email);
        user.setRole(com.example.MehdiDemoApplication.model.Role.USER);
        user.setCredits(credits);
        return user;
    }
}
