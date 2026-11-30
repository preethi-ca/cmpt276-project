
package com.cmpt276.project.config;

import jakarta.servlet.DispatcherType;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.cmpt276.project.service.GoogleLoginService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.client.web.DefaultOAuth2AuthorizationRequestResolver;
import org.springframework.security.oauth2.client.web.OAuth2AuthorizationRequestRedirectFilter;

@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            GoogleLoginService googleLoginService,
            ObjectProvider<ClientRegistrationRepository> clientRegistrations
    ) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Preserve original 403/404 errors instead of redirecting to login
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()

                        // Public pages
                        .requestMatchers(
                                "/", "/about", "/privacy", "/terms",
                                "/register", "/login",
                                "/forgot-password", "/reset-password",
                                "/css/**", "/js/**", "/images/**",
                                "/error", "/owner-assets/**",
                                "/api/salons/**", "/demo/salons/**",
                                "/salons/**"
                        ).permitAll()

                        // Google login endpoints
                        .requestMatchers(
                                "/oauth2/authorization/google",
                                "/login/oauth2/code/google"
                        ).permitAll()

                        // Allow guests to browse services and select dates/times
                        .requestMatchers(
                                "/customer/booking",
                                "/customer/booking/time"
                        ).permitAll()

                        // Customer-only pages
                        .requestMatchers("/customer", "/customer/**")
                        .hasRole("CUSTOMER")

                        // Google Calendar integration
                        .requestMatchers("/calendar/google/**")
                        .hasRole("CUSTOMER")

                        // Salon owner pages
                        .requestMatchers("/owner", "/owner/**")
                        .hasRole("SALONOWNER")

                        // All other pages require login
                        .anyRequest().authenticated())

                // Content Security Policy
                .headers(headers -> headers.contentSecurityPolicy(csp ->
                        csp.policyDirectives(
                                "default-src 'self'; style-src 'self'; script-src 'self'; " +
                                "img-src 'self' data:; object-src 'none'; " +
                                "base-uri 'self'; frame-ancestors 'none'; form-action 'self'"
                        )))

                // Login configuration
                .formLogin(form -> form
                        .loginPage("/login")
                        .defaultSuccessUrl("/dashboard", false)
                        .permitAll())

                // Logout configuration
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .permitAll());

        // Google account login
        // Only enabled when OAuth credentials are configured
        ClientRegistrationRepository registrations =
                clientRegistrations.getIfAvailable();

        if (registrations != null) {
            DefaultOAuth2AuthorizationRequestResolver resolver =
                    new DefaultOAuth2AuthorizationRequestResolver(
                            registrations,
                            OAuth2AuthorizationRequestRedirectFilter
                                    .DEFAULT_AUTHORIZATION_REQUEST_BASE_URI);

            resolver.setAuthorizationRequestCustomizer(builder ->
                    builder.additionalParameters(parameters ->
                            parameters.put("prompt", "select_account")));

            http.oauth2Login(oauth -> oauth
                    .authorizationEndpoint(endpoint -> endpoint
                            .authorizationRequestResolver(resolver))
                    .loginPage("/login")
                    .defaultSuccessUrl("/dashboard", false)
                    .failureUrl("/login?googleError")
                    .userInfoEndpoint(userInfo -> userInfo
                            .oidcUserService(googleLoginService)));
        }

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
