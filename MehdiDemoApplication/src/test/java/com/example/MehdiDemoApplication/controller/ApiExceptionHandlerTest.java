package com.example.MehdiDemoApplication.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ApiExceptionHandlerTest {

    @Test
    void handleResponseStatus_shouldReturnExpectedPayloadShape() throws Exception {
        MockMvc mockMvc = mockMvc();
        mockMvc.perform(get("/_test/error-status"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.error").value("Conflict"))
                .andExpect(jsonPath("$.message").value("Conflict from test"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    @Test
    void handleValidation_shouldReturnBadRequestPayloadShape() throws Exception {
        MockMvc mockMvc = mockMvc();
        mockMvc.perform(post("/_test/error-validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").value("name must not be blank"))
                .andExpect(jsonPath("$.timestamp").isNotEmpty());
    }

    private MockMvc mockMvc() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        return MockMvcBuilders.standaloneSetup(new TestController())
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .setMessageConverters(new JacksonJsonHttpMessageConverter())
                .build();
    }

    @RestController
    public static class TestController {

        @GetMapping("/_test/error-status")
        String statusError() {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Conflict from test");
        }

        @PostMapping("/_test/error-validation")
        String validationError(@Valid @RequestBody NameRequest request) {
            return request.name();
        }
    }

    record NameRequest(@NotBlank String name) {
    }
}
