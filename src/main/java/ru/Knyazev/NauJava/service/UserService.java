package ru.Knyazev.NauJava.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.Knyazev.NauJava.dto.request.RegistrationRequest;
import ru.Knyazev.NauJava.entity.User;
import ru.Knyazev.NauJava.exception.ConflictException;
import ru.Knyazev.NauJava.exception.ForbiddenException;
import ru.Knyazev.NauJava.exception.NotFoundException;
import ru.Knyazev.NauJava.exception.ValidationException;
import ru.Knyazev.NauJava.repository.UserRepository;

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Locale;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private static final String DEFAULT_TIMEZONE = "UTC";

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public User register(RegistrationRequest request) {
        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByUsername(username)) {
            throw new ConflictException("Логин уже занят");
        }
        if (userRepository.existsByEmail(email)) {
            throw new ConflictException("Email уже используется");
        }

        User user = User.builder()
                .username(username)
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .timezone(DEFAULT_TIMEZONE)
                .build();

        try {
            User saved = userRepository.save(user);
            log.info("Зарегистрирован пользователь: {}", username);
            return saved;
        } catch (DataIntegrityViolationException exception) {
            log.warn("Ошибка уникальности при регистрации пользователя: {}", username);
            throw new ConflictException("Пользователь с таким логином или email уже существует");
        }
    }

    public User getCurrentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            throw new ForbiddenException("Пользователь не авторизован");
        }

        User user = userRepository.findByUsername(authentication.getName());

        if (user == null) {
            throw new NotFoundException("Пользователь не найден");
        }

        return user;
    }

    @Transactional
    public User updateTimezone(String timezone) {
        User user = getCurrentUser();

        if (timezone == null || timezone.isBlank()) {
            throw new ValidationException("Укажите часовой пояс");
        }

        String normalized = timezone.trim();
        try {
            ZoneId.of(normalized);
        } catch (DateTimeException exception) {
            throw new ValidationException("Некорректный часовой пояс");
        }

        user.setTimezone(normalized);
        User saved = userRepository.save(user);
        log.info("Пользователь {} выбрал часовой пояс {}", saved.getUsername(), normalized);
        return saved;
    }
}
