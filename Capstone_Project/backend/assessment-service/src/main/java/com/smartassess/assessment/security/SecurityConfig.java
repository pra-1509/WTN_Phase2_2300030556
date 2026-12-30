package com.smartassess.assessment.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .exceptionHandling(exceptions -> exceptions
                .authenticationEntryPoint((request, response, exception) -> response.sendError(HttpStatus.UNAUTHORIZED.value()))
                .accessDeniedHandler((request, response, exception) -> response.sendError(HttpStatus.FORBIDDEN.value())))
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/actuator/health", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/v1/assessment/proctoring/events").hasRole("STUDENT")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/assessment/proctoring/**").hasAnyRole("FACULTY", "ADMIN")
                .requestMatchers(HttpMethod.GET, "/api/v1/assessment/proctoring/**").hasAnyRole("FACULTY", "ADMIN")
                .requestMatchers(HttpMethod.PATCH, "/api/v1/assessment/programming/**").hasAnyRole("FACULTY", "ADMIN")
                .requestMatchers(HttpMethod.POST, "/api/v1/assessment/attempts/*/evaluate").hasAnyRole("FACULTY", "ADMIN", "STUDENT")
                .requestMatchers(HttpMethod.GET, "/api/v1/assessment/attempts/*/answers", "/api/v1/assessment/attempts/*/programming/submissions")
                    .hasAnyRole("STUDENT", "FACULTY", "ADMIN")
                .requestMatchers("/api/v1/assessment/**").hasRole("STUDENT")
                .anyRequest().authenticated())
            .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);
        return http.build();
    }
}
