package com.vedant.quizService.config;

import com.vedant.quizService.filter.JwtHeaderFilter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Autowired
    private JwtHeaderFilter jwtHeaderFilter;


    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {

        http
                .csrf(csrf -> csrf.disable())
                .cors(cors -> {}) // ✅ enable CORS
                .addFilterBefore(jwtHeaderFilter, UsernamePasswordAuthenticationFilter.class)
                .authorizeHttpRequests(auth -> auth

                        // ✅ allow preflight requests
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // circuit breaker / retry state (not routed through the gateway)
                        .requestMatchers("/actuator/health", "/actuator/circuitbreakers", "/actuator/circuitbreakerevents", "/actuator/retries").permitAll()

                        // 🔥 ADMIN ONLY
                        .requestMatchers("/api/quiz/admin/**").hasRole("ADMIN")
                        // only admins create quizzes
                        .requestMatchers(HttpMethod.POST, "/api/quiz/create").hasRole("ADMIN")

                        // 🔥 USER + ADMIN
                        .requestMatchers("/api/quiz/**").hasAnyRole("USER", "ADMIN")

                        .anyRequest().authenticated()
                );

        return http.build();
    }
}
