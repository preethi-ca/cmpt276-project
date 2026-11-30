package com.cmpt276.project.service;

import com.cmpt276.project.model.Account;
import com.cmpt276.project.model.PasswordResetToken;
import com.cmpt276.project.model.BookingConfirmationMessage;
import com.cmpt276.project.repository.AccountRepository;
import com.cmpt276.project.repository.PasswordResetTokenRepository;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.Duration;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.cmpt276.project.model.BookingEmailResult;

@Service
public class PasswordResetService {

    private static final Logger logger =
            LoggerFactory.getLogger(PasswordResetService.class);

    private static final Duration TOKEN_LIFETIME =
            Duration.ofMinutes(30);

    private static final Duration REQUEST_COOLDOWN =
            Duration.ofSeconds(60);

    private final AccountRepository accountRepository;
    private final PasswordResetTokenRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final BrevoEmailSender emailSender;
    private final String baseUrl;

    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService(
            AccountRepository accountRepository,
            PasswordResetTokenRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            BrevoEmailSender emailSender,
            @Value("${bookeasy.base-url:http://localhost:8080}")
            String baseUrl) {

        this.accountRepository = accountRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailSender = emailSender;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    @Transactional
    public void requestPasswordReset(String email) {

        if (email == null || email.isBlank()
                || email.length() > 254) {
            return;
        }

        String normalizedEmail =
                email.trim().toLowerCase(Locale.ROOT);

        Account account = accountRepository
                .lockForVisit(normalizedEmail)
                .orElse(null);

        // Do not reveal whether the account exists.
        // Google-managed accounts cannot reset passwords.
        if (account == null || account.getGoogleSubject() != null) {
            return;
        }

        Instant now = Instant.now();

        PasswordResetToken existing = tokenRepository
                .findByAccount_Id(account.getId())
                .orElse(null);

        if (existing != null) {
            Instant createdAt = existing.getExpiresAt()
                    .minus(TOKEN_LIFETIME);

            if (now.isBefore(createdAt.plus(REQUEST_COOLDOWN))) {
                return;
            }

            tokenRepository.delete(existing);
            tokenRepository.flush();
        }

        String rawToken = generateToken();

        PasswordResetToken resetToken = new PasswordResetToken(
                account,
                hashToken(rawToken),
                now.plus(TOKEN_LIFETIME));

        tokenRepository.save(resetToken);

        String resetLink = baseUrl
                + "/reset-password?token=" + rawToken;

        BookingConfirmationMessage message =
                new BookingConfirmationMessage(
                        account.getEmail(),
                        "Reset your BookEasy password",
                        "We received a request to reset your BookEasy password.\n\n"
                        + "Reset your password using the link below:\n"
                        + resetLink
                        + "\n\nThis link expires in 30 minutes "
                        + "and can only be used once.\n\n"
                        + "If you did not request a password reset, "
                        + "you can ignore this email.\n\n"
                        + "BookEasy");

        // Send only after the token has been committed.
        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        try {
                            BookingEmailResult result = emailSender.send(message);

                            if (result != BookingEmailResult.ACCEPTED) {
                                logger.warn("Password reset email result: {}", result);
                            }
                        } catch (RuntimeException exception) {
                            logger.warn("Password reset email delivery failed.");
                        }
                    }
                });
    }

    @Transactional(readOnly = true)
    public boolean isTokenValid(String rawToken) {

        if (!hasValidTokenFormat(rawToken)) {
            return false;
        }

        return tokenRepository.findByTokenHash(hashToken(rawToken))
                .filter(token -> !token.isExpired())
                .filter(PasswordResetToken::matchesCurrentPassword)
                .filter(token ->
                        token.getAccount().getGoogleSubject() == null)
                .isPresent();
    }

    @Transactional
    public String resetPassword(
            String rawToken,
            String newPassword,
            String confirmPassword) {

        if (!hasValidTokenFormat(rawToken)) {
            throw new IllegalArgumentException(
                    "Invalid or expired reset link.");
        }

        if (newPassword == null
                || !newPassword.equals(confirmPassword)) {
            throw new IllegalArgumentException(
                    "Passwords do not match.");
        }

        if (newPassword.length() < 8
                || newPassword.length() > 64
                || newPassword.getBytes(StandardCharsets.UTF_8)
                        .length > 72) {

            throw new IllegalArgumentException(
                    "Password must be 8 to 64 characters "
                    + "and at most 72 UTF-8 bytes.");
        }

        String hash = hashToken(rawToken);

        String accountEmail = tokenRepository
                .findAccountEmailByTokenHash(hash)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid or expired reset link."));

        // Acquire locks in the same order as reset requests.
        Account account = accountRepository
                .lockForVisit(accountEmail)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid or expired reset link."));

        PasswordResetToken token = tokenRepository
                .findByTokenHashForUpdate(hash)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Invalid or expired reset link."));

        if (token.isExpired()
                || !token.matchesCurrentPassword()
                || account.getGoogleSubject() != null
                || token.getAccount().getId() != account.getId()) {

            throw new IllegalArgumentException(
                    "Invalid or expired reset link.");
        }

        account.setPasswordHash(
                passwordEncoder.encode(newPassword));

        accountRepository.save(account);

        // A successfully used token cannot be reused.
        tokenRepository.delete(token);

        return account.getEmail();
    }

    private String generateToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);

        return Base64.getUrlEncoder()
                .withoutPadding()
                .encodeToString(bytes);
    }

    private boolean hasValidTokenFormat(String token) {
        return token != null
                && token.matches("[A-Za-z0-9_-]{43}");
    }

    private String hashToken(String token) {
        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            return HexFormat.of().formatHex(
                    digest.digest(
                            token.getBytes(StandardCharsets.UTF_8)));

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable", exception);
        }
    }
}
