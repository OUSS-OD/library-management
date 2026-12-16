package com.project.library.service;

import com.project.library.entity.User;
import com.project.library.repository.UserRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private CustomUserDetailsService userDetailsService;

    private User testUser;

    @BeforeEach
    void setUp() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        testUser = new User(
                "test@library.com",
                encoder.encode("test-password"),
                "Тест",
                "Пользователь"
        );

        testUser.setId(1L);
    }

    @Test
    void loadUserByUsername_WhenUserExists_ShouldReturnUserDetails() {

        when(userRepository.findByEmail("test@library.com"))
                .thenReturn(Optional.of(testUser));

        UserDetails result = userDetailsService
                .loadUserByUsername("test@library.com");

        assertEquals(
                "test@library.com",
                result.getUsername()
        );

        assertEquals(
                testUser.getPassword(),
                result.getPassword()
        );

        assertTrue(result.isEnabled());

        assertTrue(
                result.getAuthorities()
                        .stream()
                        .anyMatch(authority ->
                                authority.getAuthority()
                                        .equals("ROLE_USER"))
        );

        verify(userRepository)
                .findByEmail("test@library.com");
    }

    @Test
    void loadUserByUsername_ShouldNormalizeEmail() {

        when(userRepository.findByEmail("test@library.com"))
                .thenReturn(Optional.of(testUser));

        UserDetails result = userDetailsService
                .loadUserByUsername("  TEST@LIBRARY.COM  ");

        assertEquals(
                "test@library.com",
                result.getUsername()
        );

        verify(userRepository)
                .findByEmail("test@library.com");
    }

    @Test
    void loadUserByUsername_WhenPasswordNotConfigured_ShouldDisableUser() {

        testUser.setPassword("NOT_CONFIGURED");

        when(userRepository.findByEmail("test@library.com"))
                .thenReturn(Optional.of(testUser));

        UserDetails result = userDetailsService
                .loadUserByUsername("test@library.com");

        assertFalse(result.isEnabled());

        verify(userRepository)
                .findByEmail("test@library.com");
    }

    @Test
    void loadUserByUsername_WhenUserNotExists_ShouldThrowException() {

        String email = "unknown@library.com";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        assertThrows(
                UsernameNotFoundException.class,
                () -> userDetailsService
                        .loadUserByUsername(email)
        );

        verify(userRepository).findByEmail(email);
    }
}