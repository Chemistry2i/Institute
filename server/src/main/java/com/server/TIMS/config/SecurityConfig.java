package com.server.TIMS.config;

import com.server.TIMS.security.JwtAuthenticationFilter;
import com.server.TIMS.security.RateLimitingFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    @Bean
    SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationFilter jwtAuthenticationFilter,
            RateLimitingFilter rateLimitingFilter,
            @Value("${app.security.expose-openapi:false}") boolean exposeOpenApi,
            @Value("${app.security.cookie-secure:true}") boolean cookieSecure) throws Exception {
        CookieCsrfTokenRepository csrfTokenRepository = CookieCsrfTokenRepository.withHttpOnlyFalse();
        csrfTokenRepository.setCookieCustomizer(cookie -> cookie.path("/").secure(cookieSecure).sameSite("Lax"));
        return http
            .csrf(csrf -> csrf
                .csrfTokenRepository(csrfTokenRepository)
                .ignoringRequestMatchers(
                    "/auth/login",
                    "/auth/login/email-code",
                    "/auth/login/verify-mfa",
                    "/auth/refresh",
                    "/auth/logout",
                    "/learning/lti/launch",
                    "/admissions/payment-webhooks/flutterwave",
                    "/notifications/providers/africastalking/delivery-report",
                    "/finance/payment-provider-webhooks/**",
                    "/learning/webhooks/plagiarism/**",
                    "/learning/webhooks/integration-attendance/**",
                    "/learning/webhooks/integration-launch/**"))
            .cors(cors -> {})
            .headers(headers -> headers
                .contentTypeOptions(Customizer.withDefaults())
                .frameOptions(frame -> frame.deny())
                .httpStrictTransportSecurity(hsts -> hsts.includeSubDomains(true).maxAgeInSeconds(31_536_000))
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                    "default-src 'self'; img-src 'self' data:; frame-ancestors 'none'; object-src 'none'; base-uri 'self'"))
                .referrerPolicy(referrer -> referrer.policy(
                    ReferrerPolicyHeaderWriter.ReferrerPolicy.NO_REFERRER))
                .permissionsPolicy(permissions -> permissions.policy(
                    "camera=(), microphone=(), geolocation=(), payment=()")))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .exceptionHandling(exceptions -> exceptions.authenticationEntryPoint(
                (request, response, exception) -> response.setStatus(401)))
            .authorizeHttpRequests(auth -> {
                auth.requestMatchers(HttpMethod.GET, "/auth/csrf").permitAll()
                    .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/login/email-code", "/auth/login/verify-mfa",
                        "/auth/refresh",
                        "/auth/logout",
                        "/auth/forgot-password", "/auth/reset-password", "/auth/activate").permitAll()
                    .requestMatchers("/actuator/health", "/admissions/catalog/**", "/admissions/portal/**",
                        "/students/id-cards/verify/**", "/documents/verify/**").permitAll()
                    .requestMatchers(HttpMethod.GET, "/learning/lti/jwks").permitAll()
                    .requestMatchers(HttpMethod.POST, "/learning/lti/launch").permitAll()
                    .requestMatchers("/examinations/external/**").permitAll()
                    .requestMatchers(HttpMethod.POST, "/admissions/payment-webhooks/flutterwave").permitAll()
                    .requestMatchers(HttpMethod.POST, "/notifications/providers/africastalking/delivery-report").permitAll()
                    .requestMatchers(HttpMethod.POST, "/finance/payment-provider-webhooks/**").permitAll()
                    .requestMatchers(HttpMethod.POST, "/learning/webhooks/plagiarism/**").permitAll()
                    .requestMatchers(HttpMethod.POST, "/learning/webhooks/integration-attendance/**").permitAll()
                    .requestMatchers(HttpMethod.POST, "/learning/webhooks/integration-launch/**").permitAll()
                    .requestMatchers("/internship/supervisor/**").permitAll()
                    .requestMatchers(HttpMethod.POST, "/admissions/applications",
                        "/staff-hiring/applications", "/staff-hiring/offers/accept",
                        "/staff-hiring/offers/decline").permitAll()
                    .requestMatchers(HttpMethod.GET, "/staff-hiring/vacancies/open").permitAll();
                if (exposeOpenApi) {
                    auth.requestMatchers("/openapi/**", "/swagger-ui/**", "/swagger-ui.html").permitAll();
                }
                auth.anyRequest().authenticated();
            })
            .addFilterBefore(rateLimitingFilter, UsernamePasswordAuthenticationFilter.class)
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class)
            .build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    @Bean
    AuthenticationManager authenticationManager(AuthenticationConfiguration configuration) throws Exception {
        return configuration.getAuthenticationManager();
    }
}
