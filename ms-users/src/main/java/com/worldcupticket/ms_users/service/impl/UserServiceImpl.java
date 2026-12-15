package com.worldcupticket.ms_users.service.impl;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.worldcupticket.ms_users.domain.User;
import com.worldcupticket.ms_users.dto.UpdateProfileRequestDTO;
import com.worldcupticket.ms_users.dto.UserDTO;
import com.worldcupticket.ms_users.exception.ResourceNotFoundException;
import com.worldcupticket.ms_users.repository.UserRepository;
import com.worldcupticket.ms_users.service.UserService;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;

    @Override
    public UserDTO getUserById(Long id) {
        return UserDTO.from(userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id)));
    }

    @Override
    public UserDTO updateProfile(Long id, UpdateProfileRequestDTO request) {
        User user = userRepository.findById(id).orElseThrow(() -> new RuntimeException("User not found"));

        if (request.name() == null || request.name().isBlank()
                || request.lastName() == null || request.lastName().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Name and last name are required");
        }

        String email = request.email() == null ? user.getEmail() : request.email().trim();
        if (email.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Email is required");
        }

        if (!email.equals(user.getEmail())) {
            userRepository.findByEmail(email).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already in use");
                }
            });
            user.setEmail(email);
        }

        user.setName(request.name().trim());
        user.setLastName(request.lastName().trim());
        return UserDTO.from(userRepository.save(user));
    }

}
