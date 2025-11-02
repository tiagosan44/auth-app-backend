package com.example.authapp.service;

import com.example.authapp.domain.RefreshToken;
import com.example.authapp.domain.User;
import com.example.authapp.exception.TokenRefreshException;
import com.example.authapp.repository.RefreshTokenRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

/**
 * Service class for refresh token operations.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RefreshTokenService {
    
    private final RefreshTokenRepository refreshTokenRepository;
    
    @Value("${jwt.refresh-expiration}")
    private Long refreshTokenDurationMs;
    
    /**
     * Create a new refresh token for user
     */
    @Transactional
    public RefreshToken createRefreshToken(User user) {
        log.info("Creating refresh token for user: {}", user.getUsername());
        
        // Delete existing refresh tokens for this user
        refreshTokenRepository.deleteByUser(user);
        
        // Create new refresh token
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .token(UUID.randomUUID().toString())
                .expiresAt(LocalDateTime.now().plusSeconds(refreshTokenDurationMs / 1000))
                .isRevoked(false)
                .build();
        
        RefreshToken savedToken = refreshTokenRepository.save(refreshToken);
        log.info("Refresh token created successfully for user: {}", user.getUsername());
        
        return savedToken;
    }
    
    /**
     * Find refresh token by token value
     */
    public Optional<RefreshToken> findByToken(String token) {
        return refreshTokenRepository.findByToken(token);
    }
    
    /**
     * Verify refresh token
     */
    public RefreshToken verifyExpiration(RefreshToken token) {
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            refreshTokenRepository.delete(token);
            throw new TokenRefreshException("Refresh token was expired. Please make a new signin request");
        }
        
        if (token.getIsRevoked()) {
            throw new TokenRefreshException("Refresh token was revoked. Please make a new signin request");
        }
        
        return token;
    }
    
    /**
     * Revoke refresh token
     */
    @Transactional
    public void revokeToken(String token) {
        log.info("Revoking refresh token");
        refreshTokenRepository.revokeToken(token);
    }
    
    /**
     * Delete refresh token
     */
    @Transactional
    public void deleteByToken(String token) {
        log.info("Deleting refresh token");
        refreshTokenRepository.findByToken(token)
                .ifPresent(refreshTokenRepository::delete);
    }
    
    /**
     * Delete all refresh tokens for user
     */
    @Transactional
    public void deleteByUser(User user) {
        log.info("Deleting all refresh tokens for user: {}", user.getUsername());
        refreshTokenRepository.deleteByUser(user);
    }
    
    /**
     * Clean up expired tokens
     */
    @Transactional
    public void deleteExpiredTokens() {
        log.info("Cleaning up expired refresh tokens");
        refreshTokenRepository.deleteExpiredTokens(LocalDateTime.now());
    }
}
