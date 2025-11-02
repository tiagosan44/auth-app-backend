package com.example.authapp.service;

import com.example.authapp.domain.Role;
import com.example.authapp.domain.User;
import com.example.authapp.dto.RegisterRequest;
import com.example.authapp.exception.BadRequestException;
import com.example.authapp.repository.RoleRepository;
import com.example.authapp.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Unit tests for UserService.
 */
@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private RoleRepository roleRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    private RegisterRequest registerRequest;
    private User user;
    private Role userRole;

    @BeforeEach
    void setUp() {
        registerRequest = RegisterRequest.builder()
                .username("testuser")
                .email("test@example.com")
                .password("password123")
                .confirmPassword("password123")
                .firstName("Test")
                .lastName("User")
                .build();

        userRole = Role.builder()
                .id(1L)
                .name(Role.RoleName.USER)
                .description("Regular user")
                .build();

        user = User.builder()
                .id(1L)
                .username("testuser")
                .email("test@example.com")
                .password("encodedPassword")
                .firstName("Test")
                .lastName("User")
                .roles(Set.of(userRole))
                .build();
    }

    @Test
    void registerUser_ShouldReturnUser_WhenValidRequest() {
        // Given
        when(userRepository.existsByUsernameOrEmail(anyString())).thenReturn(false);
        when(roleRepository.findByName(Role.RoleName.USER)).thenReturn(Optional.of(userRole));
        when(passwordEncoder.encode(anyString())).thenReturn("encodedPassword");
        when(userRepository.save(any(User.class))).thenReturn(user);

        // When
        User result = userService.registerUser(registerRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getEmail()).isEqualTo("test@example.com");
        assertThat(result.getRoles()).hasSize(1);
        assertThat(result.getRoles().iterator().next().getName()).isEqualTo(Role.RoleName.USER);

        verify(userRepository).existsByUsernameOrEmail("testuser");
        verify(roleRepository).findByName(Role.RoleName.USER);
        verify(passwordEncoder).encode("password123");
        verify(userRepository).save(any(User.class));
    }

    @Test
    void registerUser_ShouldThrowException_WhenPasswordsDoNotMatch() {
        // Given
        registerRequest.setConfirmPassword("differentPassword");

        // When & Then
        assertThatThrownBy(() -> userService.registerUser(registerRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Passwords do not match");

        verify(userRepository, never()).existsByUsernameOrEmail(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerUser_ShouldThrowException_WhenUsernameOrEmailExists() {
        // Given
        when(userRepository.existsByUsernameOrEmail(anyString())).thenReturn(true);

        // When & Then
        assertThatThrownBy(() -> userService.registerUser(registerRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Username or email already exists");

        verify(userRepository).existsByUsernameOrEmail("testuser");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void findByUsernameOrEmail_ShouldReturnUser_WhenUserExists() {
        // Given
        when(userRepository.findByUsernameOrEmail("testuser")).thenReturn(Optional.of(user));

        // When
        User result = userService.findByUsernameOrEmail("testuser");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("testuser");
        verify(userRepository).findByUsernameOrEmail("testuser");
    }

    @Test
    void findByUsernameOrEmail_ShouldThrowException_WhenUserNotFound() {
        // Given
        when(userRepository.findByUsernameOrEmail("nonexistent")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> userService.findByUsernameOrEmail("nonexistent"))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("User not found");

        verify(userRepository).findByUsernameOrEmail("nonexistent");
    }
}
