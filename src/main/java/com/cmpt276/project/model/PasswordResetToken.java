package com.cmpt276.project.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetToken {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(optional = false)
    @JoinColumn(name = "account_id", nullable = false, unique = true)
    private Account account;

    @Column(nullable = false, unique = true, length = 64)
    private String tokenHash;

    @Column(nullable = false)
    private Instant expiresAt;

    @Column(length = 255)
    private String issuedForPasswordHash;

    protected PasswordResetToken() {
    }

    public PasswordResetToken(Account account, String tokenHash,
                              Instant expiresAt) {
        this.account = account;
        this.tokenHash = tokenHash;
        this.expiresAt = expiresAt;
        this.issuedForPasswordHash = fingerprint(account.getPasswordHash());
    }

    public Account getAccount() {
        return account;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean matchesCurrentPassword() {
        return issuedForPasswordHash != null
                && issuedForPasswordHash.equals(fingerprint(account.getPasswordHash()));
    }


    private static String fingerprint(String passwordHash) {
        if (passwordHash == null) {
            return null;
        }

        try {
            return HexFormat.of().formatHex(
                    MessageDigest.getInstance("SHA-256")
                            .digest(passwordHash.getBytes(
                                    StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(
                    "SHA-256 is unavailable", exception);
        }
    }

    public boolean isExpired() {
        return !expiresAt.isAfter(Instant.now());
    }
}
