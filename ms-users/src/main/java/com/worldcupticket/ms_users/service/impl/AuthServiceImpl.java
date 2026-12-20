package com.worldcupticket.ms_users.service.impl;

import java.util.Locale;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.worldcupticket.ms_users.domain.User;
import com.worldcupticket.ms_users.dto.AuthResponseDTO;
import com.worldcupticket.ms_users.dto.LoginRequestDTO;
import com.worldcupticket.ms_users.dto.RegisterRequestDTO;
import com.worldcupticket.ms_users.enums.UserType;
import com.worldcupticket.ms_users.exception.EmailAlreadyRegisteredException;
import com.worldcupticket.ms_users.exception.InvalidCredentialsException;
import com.worldcupticket.ms_users.repository.UserRepository;
import com.worldcupticket.ms_users.service.AuthService;
import com.worldcupticket.ms_users.service.JWTService;
import com.worldcupticket.ms_users.service.LoginAttemptService;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final JWTService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;

    @Override
    public AuthResponseDTO register(RegisterRequestDTO request) {
        String email = normalizeEmail(request.email());
        if (userRepository.existsByEmail(email)) {
            throw new EmailAlreadyRegisteredException(email);
        }

        User user = new User();
        user.setName(request.name());
        user.setLastName(request.lastName());
        user.setEmail(email);
        user.setUserType(UserType.ROLE_CLIENT);
        user.setPassword(passwordEncoder.encode(request.password()));

        userRepository.save(user);

        return new AuthResponseDTO(jwtService.generateToken(user));
    }

    @Override
    public AuthResponseDTO login(LoginRequestDTO request, String clientIp) {
        String email = normalizeEmail(request.email());
        loginAttemptService.checkAllowed(email, clientIp);

        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !isPasswordValid(request.password(), user.getPassword())) {
            loginAttemptService.onFailure(email, clientIp);
            // Si este intento alcanzo el maximo, responde 429 en vez de 401.
            loginAttemptService.checkAllowed(email, clientIp);
            throw new InvalidCredentialsException();
        }

        loginAttemptService.onSuccess(email, clientIp);
        return new AuthResponseDTO(jwtService.generateToken(user));
    }

    private String normalizeEmail(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private boolean isPasswordValid(String rawPassword, String encodedPassword) {
        return rawPassword != null && passwordEncoder.matches(rawPassword, encodedPassword);
    }

}
