package com.nayaneyecare.service.auth;

import com.nayaneyecare.dto.AuthResponse;
import com.nayaneyecare.dto.LoginRequest;
import com.nayaneyecare.entity.RefreshToken;
import com.nayaneyecare.entity.User;
import com.nayaneyecare.entity.UserType;
import com.nayaneyecare.repository.UserRepository;
import com.nayaneyecare.service.RefreshTokenService;
import com.nayaneyecare.util.JwtUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Authentication strategy for ADMIN users.
 * Requires dual-password authentication (primary + secondary).
 */
@Component
public class AdminAuthStrategy implements AuthStrategy {

    private static final Logger logger = LoggerFactory.getLogger(AdminAuthStrategy.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final RefreshTokenService refreshTokenService;

    public AdminAuthStrategy(UserRepository userRepository,
                             PasswordEncoder passwordEncoder,
                             JwtUtils jwtUtils,
                             RefreshTokenService refreshTokenService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    public boolean supports(UserType userType) {
        return UserType.ADMIN == userType;
    }

    @Override
    public AuthResponse login(LoginRequest loginRequest) {
        if (loginRequest.getPassword() == null || loginRequest.getPassword().trim().isEmpty()) {
            return new AuthResponse("Password is required");
        }
        if (loginRequest.getSecondaryPassword() == null || loginRequest.getSecondaryPassword().trim().isEmpty()) {
            return new AuthResponse("Secondary password is required");
        }

        String identifier = resolveIdentifier(loginRequest);
        if (identifier.isEmpty()) {
            return new AuthResponse("Email or phone number is required");
        }

        Optional<User> userOptional = userRepository.findByEmailAndUserType(identifier, UserType.ADMIN);
        if (userOptional.isEmpty()) {
            userOptional = userRepository.findByPhoneAndUserType(identifier, UserType.ADMIN);
        }
        if (userOptional.isEmpty()) {
            return new AuthResponse("Invalid credentials");
        }

        User user = userOptional.get();
        if (!user.getIsActive()) {
            return new AuthResponse("Account is deactivated");
        }
        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            return new AuthResponse("Invalid credentials");
        }
        if (!passwordEncoder.matches(loginRequest.getSecondaryPassword(), user.getSecondaryPassword())) {
            return new AuthResponse("Invalid credentials");
        }

        String token = jwtUtils.generateTokenWithAdminRole(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getEmail(), "ADMIN");

        AuthResponse resp = buildResponse(token, user);
        resp.setRefreshToken(refreshToken.getToken());
        logger.info("Admin login successful for: {}", user.getEmail());
        return resp;
    }

    private String resolveIdentifier(LoginRequest req) {
        if (req.getEmail() != null && !req.getEmail().trim().isEmpty()) {
            return req.getEmail().toLowerCase().trim();
        }
        if (req.getPhone() != null && !req.getPhone().trim().isEmpty()) {
            return req.getPhone().trim();
        }
        return "";
    }

    private AuthResponse buildResponse(String token, User user) {
        AuthResponse response = new AuthResponse(token, user.getId(), user.getFirstName(),
                user.getLastName(), user.getEmail(), user.getUserType().name());
        response.setPhone(user.getPhone());
        response.setAddress(user.getAddress());
        return response;
    }
}
