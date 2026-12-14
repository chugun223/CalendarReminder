package ru.Knyazev.NauJava.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.Knyazev.NauJava.dto.mapper.DtoMapper;
import ru.Knyazev.NauJava.dto.response.UserResponse;
import ru.Knyazev.NauJava.service.UserService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;
    private final DtoMapper dtoMapper;

    @GetMapping("/me")
    public UserResponse currentUser() {
        return dtoMapper.toUserResponse(userService.getCurrentUser());
    }
}
