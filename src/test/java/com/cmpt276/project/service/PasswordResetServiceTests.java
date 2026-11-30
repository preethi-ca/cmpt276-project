package com.cmpt276.project.service;

import com.cmpt276.project.model.Account;
import com.cmpt276.project.model.RoleType;
import com.cmpt276.project.model.PasswordResetToken;
import com.cmpt276.project.model.BookingConfirmationMessage;
import com.cmpt276.project.model.BookingEmailResult;
import com.cmpt276.project.repository.AccountRepository;
import com.cmpt276.project.repository.PasswordResetTokenRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.mockito.ArgumentCaptor;

import java.time.Instant;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class PasswordResetServiceTests {

    @Autowired
    private PasswordResetService resetService;

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private BrevoEmailSender emailSender;

    private Account account;

    @BeforeEach
    void setUp() {
        account = accountRepository.saveAndFlush(
                new Account(
                        "Reset Test User",
                        UUID.randomUUID() + "@example.com",
                        passwordEncoder.encode("OldPassword123"),
                        RoleType.CUSTOMER));

        when(emailSender.send(any()))
                .thenReturn(BookingEmailResult.ACCEPTED);
    }

    @AfterEach
    void cleanUp() {
        tokenRepository.findByAccount_Id(account.getId())
                .ifPresent(tokenRepository::delete);

        accountRepository.deleteById(account.getId());
    }

    private String requestToken() {
        resetService.requestPasswordReset(account.getEmail());

        ArgumentCaptor<BookingConfirmationMessage> captor =
                ArgumentCaptor.forClass(BookingConfirmationMessage.class);

        verify(emailSender).send(captor.capture());

        String body = captor.getValue().getBody();

        return body.split("token=", 2)[1]
                .split("\\s+", 2)[0];
    }

    @Test
    void shouldGenerateValidResetToken() {
        String token = requestToken();

        assertTrue(resetService.isTokenValid(token));
        assertEquals(43, token.length());
    }

    @Test
    void shouldStoreHashedTokenInsteadOfRawToken() {
        String token = requestToken();

        PasswordResetToken stored = tokenRepository
                .findByAccount_Id(account.getId())
                .orElseThrow();

        assertNotEquals(token, stored.getTokenHash());
        assertEquals(64, stored.getTokenHash().length());
    }

    @Test
    void shouldResetPasswordSuccessfully() {
        String token = requestToken();

        resetService.resetPassword(
                token, "NewPassword123", "NewPassword123");

        Account updated = accountRepository
                .findById(account.getId())
                .orElseThrow();

        assertTrue(passwordEncoder.matches(
                "NewPassword123", updated.getPasswordHash()));

        assertFalse(passwordEncoder.matches(
                "OldPassword123", updated.getPasswordHash()));
    }

    @Test
    void shouldRejectReusedToken() {
        String token = requestToken();

        resetService.resetPassword(
                token, "NewPassword123", "NewPassword123");

        assertFalse(resetService.isTokenValid(token));

        assertThrows(IllegalArgumentException.class, () ->
                resetService.resetPassword(
                        token, "AnotherPassword123",
                        "AnotherPassword123"));
    }

    @Test
    void shouldRejectInvalidToken() {
        assertFalse(resetService.isTokenValid("invalid"));

        assertThrows(IllegalArgumentException.class, () ->
                resetService.resetPassword(
                        "invalid", "NewPassword123",
                        "NewPassword123"));
    }

    @Test
    void shouldRejectExpiredToken() {
        String token = requestToken();

        PasswordResetToken stored = tokenRepository
                .findByAccount_Id(account.getId())
                .orElseThrow();

        String hash = stored.getTokenHash();

        tokenRepository.delete(stored);
        tokenRepository.flush();

        tokenRepository.saveAndFlush(
                new PasswordResetToken(
                        account, hash,
                        Instant.now().minusSeconds(60)));

        assertFalse(resetService.isTokenValid(token));

        assertThrows(IllegalArgumentException.class, () ->
                resetService.resetPassword(
                        token, "NewPassword123",
                        "NewPassword123"));
    }

    @Test
    void shouldRejectMismatchedPasswords() {
        String token = requestToken();

        assertThrows(IllegalArgumentException.class, () ->
                resetService.resetPassword(
                        token, "NewPassword123",
                        "DifferentPassword123"));

        assertTrue(resetService.isTokenValid(token));
    }

    @Test
    void shouldRejectShortPassword() {
        String token = requestToken();

        assertThrows(IllegalArgumentException.class, () ->
                resetService.resetPassword(
                        token, "short", "short"));

        assertTrue(resetService.isTokenValid(token));
    }

    @Test
    void shouldIgnoreUnknownEmail() {
        resetService.requestPasswordReset(
                UUID.randomUUID() + "@example.com");

        verifyNoInteractions(emailSender);
    }

    @Test
    void shouldIgnoreGoogleAccount() {
        account.setGoogleSubject(UUID.randomUUID().toString());
        accountRepository.saveAndFlush(account);

        resetService.requestPasswordReset(account.getEmail());

        verifyNoInteractions(emailSender);

        assertTrue(tokenRepository
                .findByAccount_Id(account.getId()).isEmpty());
    }

    @Test
    void shouldEnforceRequestCooldown() {
        String token = requestToken();

        resetService.requestPasswordReset(account.getEmail());

        verify(emailSender, times(1)).send(any());

        assertTrue(resetService.isTokenValid(token));
    }

    @Test
    void shouldInvalidateTokenAfterNormalPasswordChange() {
        String token = requestToken();

        assertTrue(accountService.changePassword(
                account.getEmail(),
                "OldPassword123",
                "ChangedPassword123"));

        assertFalse(resetService.isTokenValid(token));
    }

    @Test
    void shouldHandleEmailDeliveryFailure() {
        when(emailSender.send(any()))
                .thenReturn(BookingEmailResult.REJECTED);

        assertDoesNotThrow(() ->
                resetService.requestPasswordReset(account.getEmail()));

        verify(emailSender).send(any());
    }

    @Test
    void shouldNormalizeEmail() {
        resetService.requestPasswordReset(
                " " + account.getEmail().toUpperCase(
                        java.util.Locale.ROOT) + " ");

        verify(emailSender).send(any());
    }
}
