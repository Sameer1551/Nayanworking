package com.nayaneyecare.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    private final JwtAuthFilter jwtAuthFilter;

    @Value("${app.cors.allowed-origins:http://localhost:5173}")
    private String allowedOrigins;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(authz -> authz
                // Allow ASYNC dispatches for CompletableFutures and ERROR dispatches for exceptions
                .dispatcherTypeMatchers(jakarta.servlet.DispatcherType.ASYNC, jakarta.servlet.DispatcherType.ERROR).permitAll()
                // Public endpoints – auth, signup, login
                .requestMatchers("/api/auth/**").permitAll()
                // Actuator health endpoint – public
                .requestMatchers("/actuator/health").permitAll()
                // Supplier-specific and Admin-bypass APIs – require ROLE_SUPPLIER or ROLE_ADMIN
                .requestMatchers("/api/purchases/**").hasAnyRole("SUPPLIER", "ADMIN")
                .requestMatchers("/api/bulk-purchases/**").hasAnyRole("SUPPLIER", "ADMIN")
                .requestMatchers("/api/purchase-returns/**").hasAnyRole("SUPPLIER", "ADMIN")
                .requestMatchers("/api/sales-returns/**").hasAnyRole("SUPPLIER", "ADMIN")
                .requestMatchers("/api/inventory/**").hasAnyRole("SUPPLIER", "ADMIN")
                .requestMatchers("/api/dashboard/**").hasAnyRole("SUPPLIER", "ADMIN")
                // Admin APIs – require ROLE_ADMIN
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/actuator/**").hasRole("ADMIN")
                // All other API endpoints – require authentication (any role)
                .requestMatchers("/api/**").authenticated()
                // Non-API paths – permit (serves React frontend static assets)
                .anyRequest().permitAll()
            )
            // Add JWT filter before the standard username/password filter
            .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

        // Parse comma-separated origins from configuration
        List<String> origins = Arrays.stream(allowedOrigins.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();

        // Use allowedOriginPatterns to support local network IP ranges and wildcards
        List<String> originPatterns = new java.util.ArrayList<>(origins);
        
        // Add loopback patterns on any port
        originPatterns.add("http://localhost:[*]");
        originPatterns.add("http://127.0.0.1:[*]");
        
        // Add private network IP patterns to support mobile and network testing
        originPatterns.add("http://192.168.*.*:[*]");
        originPatterns.add("http://10.*.*.*:[*]");
        originPatterns.add("http://172.16.*.*:[*]");
        originPatterns.add("http://172.17.*.*:[*]");
        originPatterns.add("http://172.18.*.*:[*]");
        originPatterns.add("http://172.19.*.*:[*]");
        originPatterns.add("http://172.20.*.*:[*]");
        originPatterns.add("http://172.21.*.*:[*]");
        originPatterns.add("http://172.22.*.*:[*]");
        originPatterns.add("http://172.23.*.*:[*]");
        originPatterns.add("http://172.24.*.*:[*]");
        originPatterns.add("http://172.25.*.*:[*]");
        originPatterns.add("http://172.26.*.*:[*]");
        originPatterns.add("http://172.27.*.*:[*]");
        originPatterns.add("http://172.28.*.*:[*]");
        originPatterns.add("http://172.29.*.*:[*]");
        originPatterns.add("http://172.30.*.*:[*]");
        originPatterns.add("http://172.31.*.*:[*]");
        originPatterns.add("http://*.local:[*]");
        
        configuration.setAllowedOriginPatterns(originPatterns);

        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        configuration.setAllowedHeaders(Arrays.asList(
                "Authorization", "Content-Type", "X-Requested-With",
                "Accept", "Origin", "X-Correlation-ID"));
        configuration.setExposedHeaders(Arrays.asList("X-Correlation-ID"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
