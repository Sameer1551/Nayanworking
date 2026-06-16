package com.nayaneyecare.service.auth;

import com.nayaneyecare.dto.AuthResponse;
import com.nayaneyecare.dto.LoginRequest;
import com.nayaneyecare.entity.UserType;

/**
 * Strategy interface for user type-specific authentication logic.
 * Each user type (SUPPLIER, CUSTOMER, ADMIN) has its own implementation.
 */
public interface AuthStrategy {

    /**
     * Returns true if this strategy handles the given user type.
     */
    boolean supports(UserType userType);

    /**
     * Perform login for the given request.
     */
    AuthResponse login(LoginRequest loginRequest);
}
