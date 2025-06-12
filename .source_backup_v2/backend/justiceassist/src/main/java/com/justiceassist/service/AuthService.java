package com.justiceassist.service;

import com.justiceassist.dto.AuthResponse;
import com.justiceassist.dto.LoginRequest;
import com.justiceassist.dto.SignupRequest;
import com.justiceassist.exception.ApiException;
import com.justiceassist.model.User;
import com.justiceassist.repository.UserRepository;
import com.justiceassist.security.JwtUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AuthService {

    private static final Logger logger = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;

    @Value("${jwt.access-token.expiration}")
    private long accessTokenExpiration;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtUtil jwtUtil) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil = jwtUtil;
    }

    public AuthResponse register(SignupRequest request) {
        logger.info("Attempting to register user: {}", request.getUsername());

        // Check if username already exists
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new ApiException("Username already exists", HttpStatus.CONFLICT, "USERNAME_EXISTS");
        }

        // Set default role if not provided
        String role = request.getRole();
        if (role == null || role.isEmpty()) {
            role = "USER";
        }

        // Create new user with encoded password
        User user = new User(
                request.getUsername(),
                passwordEncoder.encode(request.getPassword()),
                role.toUpperCase());

        userRepository.save(user);
        logger.info("User registered successfully: {}", request.getUsername());

        // Generate tokens for immediate login
        return generateTokenResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        logger.info("Login attempt for user: {}", request.getUsername());

        User user = userRepository.findByUsername(request.getUsername())
                .orElseThrow(() -> new ApiException("Invalid username or password", HttpStatus.UNAUTHORIZED,
                        "INVALID_CREDENTIALS"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new ApiException("Invalid username or password", HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS");
        }

        logger.info("User logged in successfully: {}", request.getUsername());
        return generateTokenResponse(user);
    }

    public AuthResponse refreshToken(String refreshToken) {
        logger.info("Refresh token request received");

        // Validate the refresh token
        if (!jwtUtil.validateRefreshToken(refreshToken)) {
            throw new ApiException("Invalid or expired refresh token", HttpStatus.UNAUTHORIZED,
                    "INVALID_REFRESH_TOKEN");
        }

        // Extract username from refresh token
        String username = jwtUtil.extractUsername(refreshToken);

        // Get user from database
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND, "USER_NOT_FOUND"));

        // Generate new access token (keep the same refresh token)
        String newAccessToken = jwtUtil.generateAccessToken(user.getUsername(), user.getRole());

        logger.info("Access token refreshed for user: {}", username);

        AuthResponse response = new AuthResponse();
        response.setAccessToken(newAccessToken);
        response.setRefreshToken(refreshToken); // Return same refresh token
        response.setUsername(user.getUsername());
        response.setRole(user.getRole());
        response.setExpiresIn(accessTokenExpiration / 1000); // Convert to seconds

        return response;
    }

    private AuthResponse generateTokenResponse(User user) {
        String accessToken = jwtUtil.generateAccessToken(user.getUsername(), user.getRole());
        String refreshToken = jwtUtil.generateRefreshToken(user.getUsername());

        return new AuthResponse(
                accessToken,
                refreshToken,
                user.getUsername(),
                user.getRole(),
                accessTokenExpiration / 1000 // Convert to seconds
        );
    }

    public User getUserByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new ApiException("User not found", HttpStatus.NOT_FOUND, "USER_NOT_FOUND"));
    }
}
