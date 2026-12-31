package com.trajex.backend.security;

import java.util.List;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    // ==================================================
    // 1. Password encoder
    // ==================================================

    @Bean
    public PasswordEncoder passwordEncoder() {

        return new BCryptPasswordEncoder(12);
    }

    // ==================================================
    // 2. JWT authentication converter
    // ==================================================

    @Bean
    public JwtAuthenticationConverter
            jwtAuthenticationConverter() {

        JwtGrantedAuthoritiesConverter authoritiesConverter =
                new JwtGrantedAuthoritiesConverter();

        authoritiesConverter.setAuthoritiesClaimName(
                "role"
        );

        authoritiesConverter.setAuthorityPrefix(
                "ROLE_"
        );

        JwtAuthenticationConverter authenticationConverter =
                new JwtAuthenticationConverter();

        authenticationConverter
                .setJwtGrantedAuthoritiesConverter(
                        authoritiesConverter
                );

        return authenticationConverter;
    }

    // ==================================================
    // 3. CORS configuration
    // ==================================================

    @Bean
    public UrlBasedCorsConfigurationSource
            corsConfigurationSource() {

        CorsConfiguration configuration =
                new CorsConfiguration();

        // Allowed frontend origins

        configuration.setAllowedOrigins(
                List.of(
                        "https://trajex-frontend-peach.vercel.app",
                        "http://localhost:5500",
                        "http://127.0.0.1:5500",
                        "http://localhost:5501",
                        "http://127.0.0.1:5501"
                )
        );

        // Allowed HTTP methods

        configuration.setAllowedMethods(
                List.of(
                        "GET",
                        "POST",
                        "PUT",
                        "PATCH",
                        "DELETE",
                        "OPTIONS"
                )
        );

        // Allowed request headers

        configuration.setAllowedHeaders(
                List.of(
                        "Authorization",
                        "Content-Type",
                        "Accept",
                        "Cache-Control"
                )
        );

        // Response headers accessible to frontend

        configuration.setExposedHeaders(
                List.of(
                        "Retry-After",
                        "Content-Type"
                )
        );

        // JWT authentication uses Bearer tokens

        configuration.setAllowCredentials(false);

        // Cache preflight response for one hour

        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source =
                new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration(
                "/api/**",
                configuration
        );

        return source;
    }

    // ==================================================
    // 4. Security filter chain
    // ==================================================

    @Bean
    public SecurityFilterChain securityFilterChain(
            HttpSecurity http,
            JwtAuthenticationConverter jwtAuthenticationConverter,
            UrlBasedCorsConfigurationSource corsConfigurationSource)
            throws Exception {

        http

            // Enable CORS

            .cors(cors -> cors
                .configurationSource(
                    corsConfigurationSource
                )
            )

                        // Disable CSRF for stateless JWT API

            .csrf(csrf -> csrf.disable())

            // Disable default login form

            .formLogin(form -> form.disable())

            // Disable HTTP Basic authentication

            .httpBasic(basic -> basic.disable())

            // Stateless session management

            .sessionManagement(session -> session
                .sessionCreationPolicy(
                    SessionCreationPolicy.STATELESS
                )
            )

            // Authorization rules

            .authorizeHttpRequests(auth -> auth

                .dispatcherTypeMatchers(
                    DispatcherType.ERROR
                )
                .permitAll()

                // Public GET endpoints

                .requestMatchers(
                    HttpMethod.GET,

                    "/api/health",

                    "/api/roles",

                    "/api/roles/{id:[0-9]+}",

                    "/api/roles/code/{code}",

                    "/api/roles/{id:[0-9]+}/skills",

                    "/api/roles/code/{code}/skills",

                    "/api/skills",

                    "/api/skills/{id:[0-9]+}",

                    "/api/skills/code/{code}"

                ).permitAll()

                // Public authentication endpoints

                .requestMatchers(
                    HttpMethod.POST,

                    "/api/auth/register",

                    "/api/auth/login",

                    "/api/auth/forgot-password",

                    "/api/auth/reset-password"

                ).permitAll()

                // Admin endpoints

                .requestMatchers("/api/admin/**")
                .hasRole("ADMIN")

                // All remaining endpoints require JWT

                .anyRequest().authenticated()
            )

            // JWT resource server configuration

            .oauth2ResourceServer(oauth2 -> oauth2

                .jwt(jwt -> jwt

                    .jwtAuthenticationConverter(
                        jwtAuthenticationConverter
                    )
                )
            );

        return http.build();
    }
}