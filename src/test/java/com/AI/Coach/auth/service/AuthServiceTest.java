package com.AI.Coach.auth.service;

import com.AI.Coach.auth.dto.AuthResponse;
import com.AI.Coach.auth.dto.LoginRequest;
import com.AI.Coach.auth.dto.RegisterRequest;
import com.AI.Coach.auth.entity.User;
import com.AI.Coach.auth.repository.UserRepository;
import com.AI.Coach.config.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtUtil jwtUtil;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User user;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setEmail("naman@test.com");
        registerRequest.setName("Naman");
        registerRequest.setPassword("plainPassword");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("naman@test.com");
        loginRequest.setPassword("plainPassword");

        user = new User();
        user.setEmail("naman@test.com");
        user.setName("Naman");
        user.setPassword("encodedPassword");
    }

    // ---------- register() ----------

    @Test
    void register_savesUserAndReturnsToken_whenEmailNotTaken() {
        // given
        when(userRepository.findByEmail(registerRequest.getEmail())).thenReturn(Optional.empty());
        when(passwordEncoder.encode("plainPassword")).thenReturn("encodedPassword");
        when(jwtUtil.generateToken("naman@test.com")).thenReturn("fake-jwt-token");

        // when
        AuthResponse response = authService.register(registerRequest);

        // then
        assertThat(response.getToken()).isEqualTo("fake-jwt-token");
        assertThat(response.getEmail()).isEqualTo("naman@test.com");
        assertThat(response.getName()).isEqualTo("Naman");

        verify(userRepository, times(1)).save(any(User.class));
        verify(passwordEncoder).encode("plainPassword");
    }

    @Test
    void register_throwsException_whenEmailAlreadyExists() {
        // given
        when(userRepository.findByEmail(registerRequest.getEmail())).thenReturn(Optional.of(user));

        // when / then
        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("email already exists");

        verify(userRepository, never()).save(any(User.class));
    }

    // ---------- login() ----------

    @Test
    void login_returnsToken_whenCredentialsAreValid() {
        // given
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("plainPassword", "encodedPassword")).thenReturn(true);
        when(jwtUtil.generateToken("naman@test.com")).thenReturn("fake-jwt-token");

        // when
        AuthResponse response = authService.login(loginRequest);

        // then
        assertThat(response.getToken()).isEqualTo("fake-jwt-token");
        verify(jwtUtil).generateToken("naman@test.com");
    }

    @Test
    void login_throwsException_whenUserNotFound() {
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(loginRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("user not found");
    }

    @Test
    void login_throwsException_whenPasswordIsWrong() {
        when(userRepository.findByEmail(loginRequest.getEmail())).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("plainPassword", "encodedPassword")).thenReturn(false);

        assertThatThrownBy(() -> authService.login(loginRequest))
                .isInstanceOf(RuntimeException.class)
                .hasMessage("Invalid Password");

        verify(jwtUtil, never()).generateToken(any());
    }
}