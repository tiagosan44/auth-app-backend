package com.example.authapp.service;

import com.example.authapp.domain.User;
import com.example.authapp.domain.RefreshToken;
import com.example.authapp.dto.AuthResponse;
import com.example.authapp.dto.LoginRequest;
import com.example.authapp.dto.RefreshTokenRequest;
import com.example.authapp.dto.RegisterRequest;
import com.example.authapp.util.JwtUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

/**
 * Service class for authentication operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {
    
    private final AuthenticationManager authenticationManager;
    private final UserService userService;
    private final RefreshTokenService refreshTokenService;
    private final JwtUtils jwtUtils;
    
    /**
     * Register a new user
     */
    @Transactional
    public AuthResponse register(RegisterRequest registerRequest) {
        log.info("Registering new user: {}", registerRequest.getUsername());
        
        User user = userService.registerUser(registerRequest);
        
        // Generate tokens
        String accessToken = jwtUtils.generateAccessTokenFromUsername(user.getUsername());
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);
        
        log.info("User registered successfully: {}", user.getUsername());
        
        return buildAuthResponse(accessToken, refreshToken.getToken(), user);
    }
    
    /**
     * Authenticate user and generate tokens
     */
    public AuthResponse login(LoginRequest loginRequest) {
        log.info("Authenticating user: {}", loginRequest.getUsernameOrEmail());
        
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getUsernameOrEmail(),
                        loginRequest.getPassword()
                )
        );
        
        SecurityContextHolder.getContext().setAuthentication(authentication);
        
        User user = userService.findByUsernameOrEmail(loginRequest.getUsernameOrEmail());
        
        // Generate tokens
        String accessToken = jwtUtils.generateAccessToken(authentication);
        RefreshToken refreshToken = refreshTokenService.createRefreshToken(user);
        
        log.info("User authenticated successfully: {}", user.getUsername());
        
        return buildAuthResponse(accessToken, refreshToken.getToken(), user);
    }
    
    /**
     * Refresh access token using refresh token
     */
    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest refreshTokenRequest) {
        log.info("Refreshing token");
        
        RefreshToken refreshToken = refreshTokenService.findByToken(refreshTokenRequest.getRefreshToken())
                .orElseThrow(() -> new RuntimeException("Refresh token not found"));
        
        refreshToken = refreshTokenService.verifyExpiration(refreshToken);
        
        User user = refreshToken.getUser();
        String newAccessToken = jwtUtils.generateAccessTokenFromUsername(user.getUsername());
        
        log.info("Token refreshed successfully for user: {}", user.getUsername());
        
        return buildAuthResponse(newAccessToken, refreshToken.getToken(), user);
    }
    
    /**
     * Logout user and revoke refresh token
     */
    @Transactional
    public void logout(String refreshToken) {
        log.info("Logging out user");
        refreshTokenService.revokeToken(refreshToken);
        SecurityContextHolder.clearContext();
    }
    
    /**
     * Build authentication response
     */
    private AuthResponse buildAuthResponse(String accessToken, String refreshToken, User user) {
        return AuthResponse.builder()
                .accessToken(accessToken)
                .refreshToken(refreshToken)
                .tokenType("Bearer")
                .expiresIn(jwtUtils.getTokenExpirationTime())
                .user(AuthResponse.UserInfo.builder()
                        .id(user.getId())
                        .username(user.getUsername())
                        .email(user.getEmail())
                        .firstName(user.getFirstName())
                        .lastName(user.getLastName())
                        .fullName(user.getFullName())
                        .roles(user.getRoles().stream()
                                .map(role -> role.getName().name())
                                .collect(Collectors.toList()))
                        .build())
                .build();
    }
}
