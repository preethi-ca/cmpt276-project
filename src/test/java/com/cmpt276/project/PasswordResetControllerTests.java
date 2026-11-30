package com.cmpt276.project;

import com.cmpt276.project.service.PasswordResetService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;


import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

@SpringBootTest
@AutoConfigureMockMvc
class PasswordResetControllerTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PasswordResetService passwordResetService;

    @Autowired
    private FindByIndexNameSessionRepository<? extends Session> sessionRepository;

    @Test
    void shouldShowForgotPasswordPage() throws Exception {
        mockMvc.perform(get("/forgot-password"))
                .andExpect(status().isOk())
                .andExpect(view().name("forgot-password"));
    }

    @Test
    void shouldAcceptPasswordResetRequest() throws Exception {
        mockMvc.perform(post("/forgot-password").with(csrf())
                .param("email", "test@example.com"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/forgot-password?sent"));

        verify(passwordResetService)
                .requestPasswordReset("test@example.com");
    }

    @Test
    void shouldRejectForgotPasswordWithoutCsrf() throws Exception {
        mockMvc.perform(post("/forgot-password")
                .param("email", "test@example.com"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(passwordResetService);
    }

    @Test
    void shouldShowResetFormForValidToken() throws Exception {
        when(passwordResetService.isTokenValid("valid-token"))
                .thenReturn(true);

        mockMvc.perform(get("/reset-password")
                .param("token", "valid-token"))
                .andExpect(status().isOk())
                .andExpect(view().name("reset-password"))
                .andExpect(model().attribute("validToken", true))
                .andExpect(header().string(
                        "Referrer-Policy", "no-referrer"))
                .andExpect(header().string(
                        "Cache-Control", "no-store"));
    }

    @Test
    void shouldRejectInvalidToken() throws Exception {
        when(passwordResetService.isTokenValid("invalid-token"))
                .thenReturn(false);

        mockMvc.perform(get("/reset-password")
                .param("token", "invalid-token"))
                .andExpect(status().isOk())
                .andExpect(view().name("reset-password"))
                .andExpect(model().attribute("validToken", false));
    }

    @Test
    void shouldHandleMissingToken() throws Exception {
        mockMvc.perform(get("/reset-password"))
                .andExpect(status().isOk())
                .andExpect(model().attribute("validToken", false));
    }

    @Test
    void shouldResetPasswordAndInvalidateSessions() throws Exception {
        when(passwordResetService.resetPassword(
                "valid-token", "NewPassword123", "NewPassword123"))
                .thenReturn("test@example.com");

        Session firstSession = createIndexedSession(
                sessionRepository, "test@example.com");

        Session secondSession = createIndexedSession(
                sessionRepository, "test@example.com");

        org.junit.jupiter.api.Assertions.assertEquals(
                2, sessionRepository.findByPrincipalName(
                        "test@example.com").size());

        mockMvc.perform(post("/reset-password").with(csrf())
                .param("token", "valid-token")
                .param("newPassword", "NewPassword123")
                .param("confirmPassword", "NewPassword123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?passwordReset"));

        org.junit.jupiter.api.Assertions.assertNull(
                sessionRepository.findById(firstSession.getId()));

        org.junit.jupiter.api.Assertions.assertNull(
                sessionRepository.findById(secondSession.getId()));
    }

    @Test
    void shouldDisplayPasswordValidationError() throws Exception {
        when(passwordResetService.resetPassword(
                "valid-token", "NewPassword123", "DifferentPassword123"))
                .thenThrow(new IllegalArgumentException(
                        "Passwords do not match."));

        when(passwordResetService.isTokenValid("valid-token"))
                .thenReturn(true);

        mockMvc.perform(post("/reset-password").with(csrf())
                .param("token", "valid-token")
                .param("newPassword", "NewPassword123")
                .param("confirmPassword", "DifferentPassword123"))
                .andExpect(status().isOk())
                .andExpect(view().name("reset-password"))
                .andExpect(model().attribute(
                        "error", "Passwords do not match."))
                .andExpect(model().attribute("validToken", true));


    }

    @Test
    void shouldRejectResetWithoutCsrf() throws Exception {
        mockMvc.perform(post("/reset-password")
                .param("token", "valid-token")
                .param("newPassword", "NewPassword123")
                .param("confirmPassword", "NewPassword123"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(passwordResetService);
    }

    private <S extends Session> S createIndexedSession(
            FindByIndexNameSessionRepository<S> repository,
            String email) {

        S session = repository.createSession();

        session.setAttribute(
                FindByIndexNameSessionRepository.PRINCIPAL_NAME_INDEX_NAME,
                email);

        repository.save(session);

        return session;
    }
}
