package com.project.library.service;

import com.project.library.entity.User;
import com.project.library.repository.UserRepository;
import com.project.library.service.impl.UserServiceImpl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserServiceImpl userService;

    private User testUser;

    @BeforeEach
    void setUp() {

        testUser = new User(
                "test@library.com",
                "NOT_CONFIGURED",
                "Тест",
                "Пользователь"
        );

        testUser.setId(1L);
    }

    @Test
    void findAll_ShouldReturnAllUsers() {

        when(userRepository.findAll())
                .thenReturn(List.of(testUser));

        List<User> result = userService.findAll();

        assertEquals(1, result.size());
        assertEquals(
                "test@library.com",
                result.get(0).getEmail()
        );

        verify(userRepository).findAll();
    }

    @Test
    void findById_WhenUserExists_ShouldReturnUser() {

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(testUser));

        Optional<User> result = userService.findById(1L);

        assertTrue(result.isPresent());
        assertEquals(1L, result.get().getId());

        verify(userRepository).findById(1L);
    }

    @Test
    void findById_WhenUserNotExists_ShouldReturnEmpty() {

        when(userRepository.findById(999L))
                .thenReturn(Optional.empty());

        Optional<User> result = userService.findById(999L);

        assertTrue(result.isEmpty());

        verify(userRepository).findById(999L);
    }

    @Test
    void save_ShouldPreserveNotConfiguredPassword() {

        when(userRepository.save(testUser))
                .thenReturn(testUser);

        User result = userService.save(testUser);

        assertEquals("test@library.com", result.getEmail());
        assertEquals("NOT_CONFIGURED", result.getPassword());

        verify(userRepository).save(testUser);
    }

    @Test
    void save_ShouldPreserveExistingBCryptHash() {

        BCryptPasswordEncoder encoder =
                new BCryptPasswordEncoder();

        String encodedPassword =
                encoder.encode("test-password");

        testUser.setPassword(encodedPassword);

        when(userRepository.save(testUser))
                .thenReturn(testUser);

        User result = userService.save(testUser);

        assertEquals(encodedPassword, result.getPassword());

        assertTrue(
                encoder.matches(
                        "test-password",
                        result.getPassword()
                )
        );

        verify(userRepository).save(testUser);
    }

    @Test
    void deleteById_ShouldCallRepository() {

        userService.deleteById(1L);

        verify(userRepository).deleteById(1L);
    }

    @Test
    void findByEmail_WhenUserExists_ShouldReturnUser() {

        when(userRepository.findByEmail("test@library.com"))
                .thenReturn(Optional.of(testUser));

        Optional<User> result =
                userService.findByEmail("test@library.com");

        assertTrue(result.isPresent());
        assertEquals(
                "test@library.com",
                result.get().getEmail()
        );

        verify(userRepository)
                .findByEmail("test@library.com");
    }

    @Test
    void findByEmail_WhenUserNotExists_ShouldReturnEmpty() {

        String email = "nonexistent@library.com";

        when(userRepository.findByEmail(email))
                .thenReturn(Optional.empty());

        Optional<User> result = userService.findByEmail(email);

        assertTrue(result.isEmpty());

        verify(userRepository).findByEmail(email);
    }
}