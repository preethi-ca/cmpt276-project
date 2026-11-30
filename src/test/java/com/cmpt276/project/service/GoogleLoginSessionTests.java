package com.cmpt276.project.service;

import com.cmpt276.project.model.Account;
import com.cmpt276.project.model.RoleType;
import com.cmpt276.project.repository.AccountRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.security.oauth2.core.oidc.user.DefaultOidcUser;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.jdbc.JdbcIndexedSessionRepository;
import org.springframework.session.Session;
import org.springframework.session.FindByIndexNameSessionRepository;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@SpringBootTest(properties = {
        "spring.session.jdbc.initialize-schema=always"
})
class GoogleLoginSessionTests {

    @Autowired
    private JdbcIndexedSessionRepository sessionRepository;

    @Test
    void shouldSaveAndReloadGoogleAuthenticatedSession() {

        AccountRepository accountRepository =
                mock(AccountRepository.class);

        PasswordEncoder passwordEncoder =
                mock(PasswordEncoder.class);

        GoogleLoginService googleLoginService =
                new GoogleLoginService(
                        accountRepository, passwordEncoder);

        String email = "customer@test.com";
        String subject = "google-session-test";

        Account account = new Account(
                "Test Customer",
                email,
                "unused-password-hash",
                RoleType.CUSTOMER);

        account.setGoogleSubject(subject);

        when(accountRepository.findByGoogleSubject(subject))
                .thenReturn(Optional.of(account));

        OidcIdToken idToken = new OidcIdToken(
                "test-id-token",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of(
                        "sub", subject,
                        "email", "Customer@Test.COM",
                        "email_verified", true,
                        "name", "Test Customer"));

        OidcUser googleUser =
                new DefaultOidcUser(List.of(), idToken);

        OidcUser principal =
                googleLoginService.processGoogleUser(googleUser);

        OAuth2AuthenticationToken authentication =
                new OAuth2AuthenticationToken(
                        principal,
                        principal.getAuthorities(),
                        "google");

        SecurityContext context =
                new SecurityContextImpl(authentication);

        verifySessionPersistence(
                sessionRepository, context, email, subject);
    }

    private <S extends Session> void verifySessionPersistence(
            FindByIndexNameSessionRepository<S> sessionRepository,
            SecurityContext context,
            String email,
            String subject) {

        S session = sessionRepository.createSession();

        String sessionId = session.getId();

        try {
            session.setAttribute(
                    HttpSessionSecurityContextRepository
                            .SPRING_SECURITY_CONTEXT_KEY,
                    context);

            sessionRepository.save(session);

            S restoredSession =
                    sessionRepository.findById(sessionId);

            assertNotNull(restoredSession);

            SecurityContext restoredContext =
                    restoredSession.getAttribute(
                            HttpSessionSecurityContextRepository
                                    .SPRING_SECURITY_CONTEXT_KEY);

            assertNotNull(restoredContext);
            assertNotNull(restoredContext.getAuthentication());

            var restoredAuthentication =
                    restoredContext.getAuthentication();

            assertTrue(restoredAuthentication.isAuthenticated());
            assertEquals(email, restoredAuthentication.getName());

            assertTrue(restoredAuthentication.getAuthorities()
                    .stream()
                    .anyMatch(authority ->
                            authority.getAuthority()
                                    .equals("ROLE_CUSTOMER")));

            OidcUser restoredPrincipal = assertInstanceOf(
                    OidcUser.class,
                    restoredAuthentication.getPrincipal());

            assertEquals(subject, restoredPrincipal.getSubject());
            assertEquals(email, restoredPrincipal.getName());

            assertTrue(sessionRepository
                    .findByPrincipalName(email)
                    .containsKey(sessionId));

        } finally {
            sessionRepository.deleteById(sessionId);
        }
    }
}
