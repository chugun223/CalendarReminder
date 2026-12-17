package ru.Knyazev.NauJava.service;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import ru.Knyazev.NauJava.dto.request.RegistrationRequest;
import ru.Knyazev.NauJava.entity.User;
import ru.Knyazev.NauJava.exception.ConflictException;
import ru.Knyazev.NauJava.exception.ForbiddenException;
import ru.Knyazev.NauJava.exception.NotFoundException;
import ru.Knyazev.NauJava.exception.ValidationException;
import ru.Knyazev.NauJava.repository.UserRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {
    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    private UserService userService;

    @BeforeEach
    void setUp() {
        userService = new UserService(userRepository, passwordEncoder);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void registerNormalizesFieldsAndEncodesPassword() {
        RegistrationRequest request = RegistrationRequest.builder()
                .username("  ivanov  ")
                .email("Ivanov@Example.COM")
                .password("password123")
                .build();

        when(userRepository.existsByUsername("ivanov")).thenReturn(false);
        when(userRepository.existsByEmail("ivanov@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User saved = userService.register(request);

        assertEquals("ivanov", saved.getUsername());
        assertEquals("ivanov@example.com", saved.getEmail());
        assertEquals("hashed-password", saved.getPassword());
        assertEquals("UTC", saved.getTimezone());
        verify(userRepository).save(saved);
    }

    @Test
    void registerThrowsConflictWhenUsernameExists() {
        RegistrationRequest request = RegistrationRequest.builder()
                .username("ivanov")
                .email("ivanov@example.com")
                .password("password123")
                .build();
        when(userRepository.existsByUsername("ivanov")).thenReturn(true);

        ConflictException exception = assertThrows(ConflictException.class, () -> userService.register(request));

        assertEquals("Логин уже занят", exception.getMessage());
        verify(userRepository, never()).existsByEmail(anyString());
        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerThrowsConflictWhenEmailExists() {
        RegistrationRequest request = RegistrationRequest.builder()
                .username("ivanov")
                .email("ivanov@example.com")
                .password("password123")
                .build();
        when(userRepository.existsByUsername("ivanov")).thenReturn(false);
        when(userRepository.existsByEmail("ivanov@example.com")).thenReturn(true);

        ConflictException exception = assertThrows(ConflictException.class, () -> userService.register(request));

        assertEquals("Email уже используется", exception.getMessage());
        verify(passwordEncoder, never()).encode(anyString());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void registerConvertsDataIntegrityViolationToConflict() {
        RegistrationRequest request = RegistrationRequest.builder()
                .username("ivanov")
                .email("ivanov@example.com")
                .password("password123")
                .build();
        when(userRepository.existsByUsername("ivanov")).thenReturn(false);
        when(userRepository.existsByEmail("ivanov@example.com")).thenReturn(false);
        when(passwordEncoder.encode("password123")).thenReturn("hashed-password");
        when(userRepository.save(any(User.class))).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThrows(ConflictException.class, () -> userService.register(request));
    }

    @Test
    void getCurrentUserReturnsAuthenticatedUser() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("ivanov");
        SecurityContextHolder.getContext().setAuthentication(authentication);

        User user = User.builder().id(1L).username("ivanov").build();
        when(userRepository.findByUsername("ivanov")).thenReturn(user);

        assertSame(user, userService.getCurrentUser());
    }

    @Test
    void getCurrentUserThrowsForbiddenWhenNotAuthenticated() {
        assertThrows(ForbiddenException.class, () -> userService.getCurrentUser());
    }

    @Test
    void getCurrentUserThrowsForbiddenForAnonymousAuthentication() {
        AnonymousAuthenticationToken anonymous = new AnonymousAuthenticationToken(
                "key", "anonymousUser", AuthorityUtils.createAuthorityList("ROLE_ANONYMOUS"));
        SecurityContextHolder.getContext().setAuthentication(anonymous);

        assertThrows(ForbiddenException.class, () -> userService.getCurrentUser());
    }

    @Test
    void getCurrentUserThrowsNotFoundWhenUserMissing() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("ghost");
        SecurityContextHolder.getContext().setAuthentication(authentication);
        when(userRepository.findByUsername("ghost")).thenReturn(null);

        assertThrows(NotFoundException.class, () -> userService.getCurrentUser());
    }

    @Test
    void updateTimezoneValidatesAndSaves() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("ivanov");
        SecurityContextHolder.getContext().setAuthentication(authentication);
        User user = User.builder().id(1L).username("ivanov").timezone("UTC").build();
        when(userRepository.findByUsername("ivanov")).thenReturn(user);
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> invocation.getArgument(0));

        User updated = userService.updateTimezone("  Asia/Yekaterinburg  ");

        assertEquals("Asia/Yekaterinburg", updated.getTimezone());
        verify(userRepository).save(user);
    }

    @Test
    void updateTimezoneRejectsInvalidZone() {
        Authentication authentication = mock(Authentication.class);
        when(authentication.isAuthenticated()).thenReturn(true);
        when(authentication.getName()).thenReturn("ivanov");
        SecurityContextHolder.getContext().setAuthentication(authentication);
        User user = User.builder().id(1L).username("ivanov").timezone("UTC").build();
        when(userRepository.findByUsername("ivanov")).thenReturn(user);

        ValidationException exception = assertThrows(ValidationException.class,
                () -> userService.updateTimezone("Not/AZone"));

        assertEquals("Некорректный часовой пояс", exception.getMessage());
        assertEquals("UTC", user.getTimezone());
        verify(userRepository, never()).save(any(User.class));
    }
}
