package com.nayaneyecare.service;

import com.nayaneyecare.dto.AuthResponse;
import com.nayaneyecare.dto.LoginRequest;
import com.nayaneyecare.dto.SignupRequest;
import com.nayaneyecare.entity.RefreshToken;
import com.nayaneyecare.entity.User;
import com.nayaneyecare.entity.UserType;
import com.nayaneyecare.entity.Customer;
import com.nayaneyecare.repository.UserRepository;
import com.nayaneyecare.repository.CustomerRepository;
import com.nayaneyecare.service.auth.AuthStrategy;
import com.nayaneyecare.util.JwtUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final CustomerService customerService;
    private final SupplierFileService supplierFileService;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtils jwtUtils;
    private final UniqueKeyService uniqueKeyService;
    private final RefreshTokenService refreshTokenService;
    private final List<AuthStrategy> authStrategies;

    public AuthService(UserRepository userRepository,
                       CustomerRepository customerRepository,
                       CustomerService customerService,
                       SupplierFileService supplierFileService,
                       PasswordEncoder passwordEncoder,
                       JwtUtils jwtUtils,
                       UniqueKeyService uniqueKeyService,
                       RefreshTokenService refreshTokenService,
                       List<AuthStrategy> authStrategies) {
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.customerService = customerService;
        this.supplierFileService = supplierFileService;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtils = jwtUtils;
        this.uniqueKeyService = uniqueKeyService;
        this.refreshTokenService = refreshTokenService;
        this.authStrategies = authStrategies;
    }

    public AuthResponse signup(SignupRequest signupRequest) {
        try {
            if (!signupRequest.isAgreeToTerms()) {
                return new AuthResponse("You must agree to the terms and conditions");
            }

            UserType userType;
            try {
                userType = UserType.valueOf(signupRequest.getUserType().toUpperCase());
            } catch (IllegalArgumentException e) {
                return new AuthResponse("Invalid user type");
            }

        if (userType == UserType.SUPPLIER) {
            return new AuthResponse("Supplier registration is restricted. Please contact Admin for account creation.");
        }

        return signupCustomer(signupRequest, userType);

    } catch (Exception e) {
        logger.error("Registration failed", e);
        return new AuthResponse("Registration failed: " + e.getMessage());
    }
}

    /**
     * Handle customer signup using the customers table as the primary store.
     */
    private AuthResponse signupCustomer(SignupRequest signupRequest, UserType userType) {
        String email = signupRequest.getEmail();
        String phone = signupRequest.getPhone();
        boolean hasEmail = email != null && !email.trim().isEmpty();
        boolean hasPhone = phone != null && !phone.trim().isEmpty();

        if (!hasEmail && !hasPhone) {
            return new AuthResponse("Email or phone number is required");
        }
        if (hasEmail && customerRepository.existsByEmail(email.toLowerCase().trim())) {
            return new AuthResponse("Email is already registered as a customer");
        }
        if (hasPhone && customerRepository.existsByMobileNo(phone.trim())) {
            return new AuthResponse("Phone number is already registered as a customer");
        }
        if (signupRequest.getAddress() == null || signupRequest.getAddress().trim().isEmpty()) {
            return new AuthResponse("Address is required for customers");
        }

        // Generate unique key for row-level data isolation
        String uniqueKey = uniqueKeyService.generateUniqueSupplierKey();

        Customer customer = new Customer();
        customer.setId(customerService.getNextAvailableCustomerId());
        customer.setFullName(signupRequest.getFirstName().trim() + " " + signupRequest.getLastName().trim());
        customer.setMobileNo(hasPhone ? phone.trim() : null);
        customer.setEmail(hasEmail ? email.toLowerCase().trim() : null);
        customer.setAddress(signupRequest.getAddress().trim());
        customer.setPassword(passwordEncoder.encode(signupRequest.getPassword()));
        customer.setIsActive(true);
        customer.setBranchName(com.nayaneyecare.util.Constants.DEFAULT_BRANCH);
        customer.setTitle("Mr.");
        customer.setUniqueKey(uniqueKey);

        Customer savedCustomer = customerService.createCustomer(customer);
        String token = jwtUtils.generateTokenForCustomer(
                savedCustomer,
                signupRequest.getFirstName().trim(),
                signupRequest.getLastName().trim());

        logger.info("Customer signup successful for: {} (customer ID: {})",
                savedCustomer.getEmail() != null ? savedCustomer.getEmail() : savedCustomer.getMobileNo(),
                savedCustomer.getId());

        return buildCustomerAuthResponse(token, savedCustomer,
                signupRequest.getFirstName().trim(),
                signupRequest.getLastName().trim(),
                userType.name());
    }

    public AuthResponse login(LoginRequest loginRequest) {
        try {
            UserType userType;
            try {
                userType = UserType.valueOf(loginRequest.getUserType().toUpperCase());
            } catch (IllegalArgumentException e) {
                return new AuthResponse("Invalid user type");
            }

            // Delegate to the matching auth strategy
            return authStrategies.stream()
                    .filter(strategy -> strategy.supports(userType))
                    .findFirst()
                    .map(strategy -> strategy.login(loginRequest))
                    .orElse(new AuthResponse("Unsupported user type: " + userType));

        } catch (Exception e) {
            logger.error("Login failed", e);
            return new AuthResponse("Login failed: " + e.getMessage());
        }
    }

    /**
     * Handle admin login — requires dual-password authentication.
     */
    private AuthResponse loginAdmin(LoginRequest loginRequest) {
        if (loginRequest.getPassword() == null || loginRequest.getPassword().trim().isEmpty()) {
            return new AuthResponse("Password is required");
        }
        if (loginRequest.getSecondaryPassword() == null || loginRequest.getSecondaryPassword().trim().isEmpty()) {
            return new AuthResponse("Secondary password is required");
        }

        Optional<User> userOptional = Optional.empty();

        String identifier = (loginRequest.getEmail() != null && !loginRequest.getEmail().trim().isEmpty())
                ? loginRequest.getEmail().toLowerCase().trim()
                : (loginRequest.getPhone() != null ? loginRequest.getPhone().trim() : "");

        if (identifier.isEmpty()) {
            return new AuthResponse("Email or phone number is required");
        }

        // Try email first, then phone
        userOptional = userRepository.findByEmailAndUserType(identifier, UserType.ADMIN);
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

        // Verify primary password
        if (!passwordEncoder.matches(loginRequest.getPassword(), user.getPassword())) {
            return new AuthResponse("Invalid credentials");
        }

        // Verify secondary password
        if (!passwordEncoder.matches(loginRequest.getSecondaryPassword(), user.getSecondaryPassword())) {
            return new AuthResponse("Invalid credentials");
        }

        String token = jwtUtils.generateTokenWithAdminRole(user);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getEmail(), "ADMIN");
        AuthResponse resp = buildUserAuthResponse(token, user);
        resp.setRefreshToken(refreshToken.getToken());
        logger.info("Admin login successful for: {}", user.getEmail());
        return resp;
    }

    /**
     * Handle supplier login — MySQL is the only source of truth.
     * The old JSON fallback has been removed.
     */
    private AuthResponse loginSupplier(LoginRequest loginRequest) {
        if (loginRequest.getPassword() == null || loginRequest.getPassword().trim().isEmpty()) {
            return new AuthResponse("Password is required");
        }

        Optional<User> userOptional = Optional.empty();

        String identifier = (loginRequest.getEmail() != null && !loginRequest.getEmail().trim().isEmpty())
                ? loginRequest.getEmail().toLowerCase().trim()
                : (loginRequest.getPhone() != null ? loginRequest.getPhone().trim() : "");

        if (identifier.isEmpty()) {
            return new AuthResponse("Email or phone number is required");
        }

        // Try email first, then phone
        userOptional = userRepository.findByEmailAndUserType(identifier, UserType.SUPPLIER);
        if (userOptional.isEmpty()) {
            userOptional = userRepository.findByPhoneAndUserType(identifier, UserType.SUPPLIER);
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

        String token = jwtUtils.generateTokenWithSupplierKey(user, user.getUniqueSupplierKey());
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user.getEmail(), "SUPPLIER");
        AuthResponse resp = buildUserAuthResponse(token, user);
        resp.setRefreshToken(refreshToken.getToken());
        logger.info("Supplier login successful for: {}", user.getEmail());
        return resp;
    }

    /**
     * Handle customer login from the customers table.
     */
    private AuthResponse loginCustomer(LoginRequest loginRequest, UserType userType) {
        Optional<Customer> customerOptional;

        String identifier = (loginRequest.getEmail() != null && !loginRequest.getEmail().trim().isEmpty())
                ? loginRequest.getEmail().toLowerCase().trim()
                : (loginRequest.getPhone() != null ? loginRequest.getPhone().trim() : "");

        if (identifier.isEmpty()) {
            return new AuthResponse("Email or phone number is required");
        }
        if (loginRequest.getPassword() == null || loginRequest.getPassword().trim().isEmpty()) {
            return new AuthResponse("Password is required");
        }

        // Try email first, then phone
        customerOptional = customerRepository.findByEmail(identifier);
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
        if (loginRequest.getPassword() != null &&
                !passwordEncoder.matches(loginRequest.getPassword(), customer.getPassword())) {
            return new AuthResponse("Invalid credentials");
        }

        String[] names = splitFullName(customer.getFullName());
        String token = jwtUtils.generateTokenForCustomer(customer, names[0], names[1]);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(
                customer.getEmail() != null ? customer.getEmail() : customer.getMobileNo(), "CUSTOMER");
        AuthResponse resp = buildCustomerAuthResponse(token, customer, names[0], names[1], userType.name());
        resp.setRefreshToken(refreshToken.getToken());
        return resp;
    }

    public AuthResponse updateProfile(String email, User updates) {
        try {
            Optional<User> userOptional = userRepository.findByEmail(email);
            if (userOptional.isEmpty()) {
                return new AuthResponse("User not found");
            }

            User user = userOptional.get();
            
            // Update basic info
            if (updates.getFirstName() != null) user.setFirstName(updates.getFirstName().trim());
            if (updates.getLastName() != null) user.setLastName(updates.getLastName().trim());
            if (updates.getPhone() != null) user.setPhone(updates.getPhone().trim());
            
            // Update supplier info
            if (user.getUserType() == UserType.SUPPLIER) {
                if (updates.getCompanyName() != null) user.setCompanyName(updates.getCompanyName().trim());
                if (updates.getBusinessAddress() != null) user.setBusinessAddress(updates.getBusinessAddress().trim());
                if (updates.getAddress() != null) user.setAddress(updates.getAddress().trim());
                if (updates.getGstNumber() != null) {
                    String gst = updates.getGstNumber().trim().toUpperCase();
                    if (!supplierFileService.isValidGstNumber(gst)) {
                        return new AuthResponse("Invalid GST number format");
                    }
                    user.setGstNumber(gst);
                }
            }

            User savedUser = userRepository.save(user);
            logger.info("Profile updated successfully for: {}", savedUser.getEmail());
            
            return buildUserAuthResponse(null, savedUser);

        } catch (Exception e) {
            logger.error("Profile update failed", e);
            return new AuthResponse("Profile update failed: " + e.getMessage());
        }
    }

    public AuthResponse getUserProfile(String identifier) {
        Optional<User> userOptional = userRepository.findByEmail(identifier);
        if (userOptional.isPresent()) {
            return buildUserAuthResponse(null, userOptional.get());
        }

        Optional<Customer> customerOptional = customerRepository.findByEmail(identifier);
        if (customerOptional.isEmpty()) {
            customerOptional = customerRepository.findByMobileNo(identifier);
        }
        if (customerOptional.isPresent()) {
            Customer customer = customerOptional.get();
            String[] names = splitFullName(customer.getFullName());
            return buildCustomerAuthResponse(null, customer, names[0], names[1], UserType.CUSTOMER.name());
        }

        return new AuthResponse("User not found");
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    /**
     * Re-issues an access token for a user during refresh token rotation.
     * Returns null if the user cannot be found.
     */
    public String reissueAccessToken(String email, String userType) {
        if ("ADMIN".equalsIgnoreCase(userType)) {
            return userRepository.findByEmailAndUserType(email, UserType.ADMIN)
                    .map(jwtUtils::generateTokenWithAdminRole)
                    .orElse(null);
        }
        if ("SUPPLIER".equalsIgnoreCase(userType)) {
            return userRepository.findByEmailAndUserType(email, UserType.SUPPLIER)
                    .map(user -> jwtUtils.generateTokenWithSupplierKey(user, user.getUniqueSupplierKey()))
                    .orElse(null);
        }
        // Customer
        java.util.Optional<Customer> customerOpt = customerRepository.findByEmail(email);
        if (customerOpt.isEmpty()) {
            customerOpt = customerRepository.findByMobileNo(email);
        }
        return customerOpt.map(customer -> {
            String[] names = splitFullName(customer.getFullName());
            return jwtUtils.generateTokenForCustomer(customer, names[0], names[1]);
        }).orElse(null);
    }

    private String[] splitFullName(String fullName) {
        String trimmed = fullName == null ? "" : fullName.trim();
        if (trimmed.isEmpty()) return new String[]{"", ""};
        String[] parts = trimmed.split("\\s+", 2);
        return new String[]{parts[0], parts.length > 1 ? parts[1] : ""};
    }

    private AuthResponse buildUserAuthResponse(String token, User user) {
        AuthResponse response = new AuthResponse(token, user.getId(), user.getFirstName(),
                user.getLastName(), user.getEmail(), user.getUserType().name());
        response.setPhone(user.getPhone());
        response.setAddress(user.getAddress());
        
        if (user.getUserType() == UserType.SUPPLIER) {
            response.setCompanyName(user.getCompanyName());
            response.setGstNumber(user.getGstNumber());
            response.setBusinessAddress(user.getBusinessAddress());
        }
        
        return response;
    }

    private AuthResponse buildCustomerAuthResponse(String token, Customer customer,
            String firstName, String lastName, String userType) {
        AuthResponse response = new AuthResponse(token, customer.getId(), firstName,
                lastName, customer.getEmail(), userType);
        response.setPhone(customer.getMobileNo());
        return response;
    }
}
