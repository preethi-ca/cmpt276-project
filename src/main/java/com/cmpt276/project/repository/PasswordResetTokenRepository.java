package com.cmpt276.project.repository;

import com.cmpt276.project.model.PasswordResetToken;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PasswordResetTokenRepository
        extends JpaRepository<PasswordResetToken, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from PasswordResetToken t where t.tokenHash = :hash")
    Optional<PasswordResetToken> findByTokenHashForUpdate(
            @Param("hash") String hash);

    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    @Query("select t.account.email from PasswordResetToken t where t.tokenHash = :hash")
    Optional<String> findAccountEmailByTokenHash(
            @Param("hash") String hash);

    Optional<PasswordResetToken> findByAccount_Id(int accountId);

    void deleteByAccount_Id(int accountId);
}
