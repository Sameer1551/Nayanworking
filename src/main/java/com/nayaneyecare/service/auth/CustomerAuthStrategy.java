package com.nayaneyecare.service.auth;

import com.nayaneyecare.dto.AuthResponse;
import com.nayaneyecare.dto.LoginRequest;
import com.nayaneyecare.entity.Customer;
import com.nayaneyecare.entity.RefreshToken;
import com.nayaneyecare.entity.UserType;
import com.nayaneyecare.repository.CustomerRepository;
import com.nayaneyecare.service.RefreshTokenService;
import com.nayaneyecare.util.JwtUtils;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Authentication strategy for CUSTOMER users.
 * Authenticates against the customers table.
 */
@Component
public class CustomerAuthStrategy implements AuthStrategy {

    private final CustomerRepository customerRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final RefreshTokenService refreshTokenService;

    public CustomerAuthStrategy(CustomerRepository customerRepository,
                                PasswordEncoder passwordEncoder,
                                JwtUtils jwtUtils,
                                RefreshTokenService refreshTokenService) {
        this.customerRepository = customerRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.refreshTokenService = refreshTokenService;
    }

    @Override
    public boolean supports(UserType userType) {
        return UserType.CUSTOMER == userType;
    }

    @Override
    public AuthResponse login(LoginRequest loginRequest) {
        String identifier = resolveIdentifier(loginRequest);
        if (identifier.isEmpty()) {
            return new AuthResponse("Email or phone number is required");
        }
        if (loginRequest.getPassword() == null || loginRequest.getPassword().trim().isEmpty()) {
            return new AuthResponse("Password is required");
        }

        Optional<Customer> customerOptional = customerRepository.findByEmail(identifier);
        if (customerOptional.isEmpty()) {
            customerOptional = customerRepository.findByMobileNo(identifier);
        }
        if (customerOptional.isEmpty()) {
            return new AuthResponse("Invalid credentials");
        }

        Customer customer = customerOptional.get();
        if (Boolean.FALSE.equals(customer.getIsActive())) {
            return new AuthResponse("Account is deactivated");
        }
        if (!passwordEncoder.matches(loginRequest.getPassword(), customer.getPassword())) {
            return new AuthResponse("Invalid credentials");
        }

        String[] names = splitFullName(customer.getFullName());
        String token = jwtUtils.generateTokenForCustomer(customer, names[0], names[1]);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(
                customer.getEmail() != null ? customer.getEmail() : customer.getMobileNo(), "CUSTOMER");

        AuthResponse resp = new AuthResponse(token, customer.getId(), names[0], names[1],
                customer.getEmail(), UserType.CUSTOMER.name());
        resp.setPhone(customer.getMobileNo());
        resp.setRefreshToken(refreshToken.getToken());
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

    private String[] splitFullName(String fullName) {
        String trimmed = fullName == null ? "" : fullName.trim();
        if (trimmed.isEmpty()) return new String[]{"", ""};
        String[] parts = trimmed.split("\\s+", 2);
        return new String[]{parts[0], parts.length > 1 ? parts[1] : ""};
    }
}
