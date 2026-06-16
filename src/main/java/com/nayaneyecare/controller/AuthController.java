package com.nayaneyecare.controller;

import com.nayaneyecare.dto.AuthResponse;
import com.nayaneyecare.dto.LoginRequest;
import com.nayaneyecare.dto.SignupRequest;
import com.nayaneyecare.entity.RefreshToken;
import com.nayaneyecare.service.AuthService;
import com.nayaneyecare.service.RefreshTokenService;
import com.nayaneyecare.util.JwtUtils;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Tag(name = "Authentication", description = "User authentication, token management, and profile")
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final JwtUtils jwtUtils;
    private final RefreshTokenService refreshTokenService;

    public AuthController(AuthService authService, JwtUtils jwtUtils, RefreshTokenService refreshTokenService) {
        this.authService = authService;
        this.jwtUtils = jwtUtils;
        this.refreshTokenService = refreshTokenService;
    }

    @PostMapping("/signup")
    public ResponseEntity<AuthResponse> signup(@Valid @RequestBody SignupRequest signupRequest) {
        AuthResponse response = authService.signup(signupRequest);

        if (response.getToken() != null) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest loginRequest) {
        AuthResponse response = authService.login(loginRequest);

        if (response.getToken() != null) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Refresh token endpoint — rotates the refresh token and issues a new access token.
     */
    @PostMapping("/refresh")
    public ResponseEntity<?> refreshToken(@RequestBody Map<String, String> request) {
        String refreshTokenStr = request.get("refreshToken");
        if (refreshTokenStr == null || refreshTokenStr.isBlank()) {
            return ResponseEntity.badRequest().body(new AuthResponse("Refresh token is required"));
        }

        try {
            RefreshToken validated = refreshTokenService.validateRefreshToken(refreshTokenStr);
            RefreshToken newToken = refreshTokenService.rotateRefreshToken(validated);

            // Re-issue access token
            String accessToken = authService.reissueAccessToken(validated.getUserEmail(), validated.getUserType());
            if (accessToken == null) {
                return ResponseEntity.badRequest().body(new AuthResponse("User not found"));
            }

            AuthResponse response = authService.getUserProfile(validated.getUserEmail());
            response.setToken(accessToken);
            response.setRefreshToken(newToken.getToken());
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(new AuthResponse(e.getMessage()));
        }
    }

    @GetMapping("/profile")
    public ResponseEntity<AuthResponse> getUserProfile(
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        String email = getEmailFromHeader(authHeader);
        if (email == null) {
            return ResponseEntity.badRequest().body(new AuthResponse("User not authenticated or token invalid"));
        }

        AuthResponse response = authService.getUserProfile(email);

        if (response.getEmail() != null) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.badRequest().body(response);
        }
    }

    @PutMapping("/profile")
    public ResponseEntity<AuthResponse> updateProfile(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody com.nayaneyecare.entity.User updates) {
        String email = getEmailFromHeader(authHeader);
        if (email == null) {
            return ResponseEntity.badRequest().body(new AuthResponse("User not authenticated or token invalid"));
        }

        AuthResponse response = authService.updateProfile(email, updates);

        if (response.getMessage() == null) {
            return ResponseEntity.ok(response);
        } else {
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Logout — revokes all refresh tokens for the authenticated user.
     */
    @PostMapping("/logout")
    public ResponseEntity<AuthResponse> logout(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody(required = false) Map<String, String> body) {

        String email = getEmailFromHeader(authHeader);
        if (email != null) {
            refreshTokenService.revokeAllUserTokens(email);
        }
        return ResponseEntity.ok(new AuthResponse("Logged out successfully"));
    }

    @GetMapping("/validate")
    public ResponseEntity<AuthResponse> validateToken(@RequestHeader("Authorization") String authHeader) {
        try {
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                String email = jwtUtils.getUsernameFromToken(token);

                if (jwtUtils.validateToken(token, email)) {
                    AuthResponse response = authService.getUserProfile(email);
                    return ResponseEntity.ok(response);
                } else {
                    return ResponseEntity.badRequest().body(new AuthResponse("Invalid token"));
                }
            } else {
                return ResponseEntity.badRequest().body(new AuthResponse("Invalid authorization header"));
            }
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(new AuthResponse("Token validation failed"));
        }
    }

    private String getEmailFromHeader(String authHeader) {
        try {
            if (authHeader != null && authHeader.startsWith("Bearer ")) {
                String token = authHeader.substring(7);
                String email = jwtUtils.getUsernameFromToken(token);

                if (jwtUtils.validateToken(token, email)) {
                    return email;
                }
            }
        } catch (Exception e) {
            // Silently fail — caller handles null
        }
        return null;
    }
} 