package com.worldcupticket.ms_users.service.impl;

import org.springframework.stereotype.Service;

import com.worldcupticket.ms_users.domain.User;
import com.worldcupticket.ms_users.dto.UpdateProfileRequestDTO;
import com.worldcupticket.ms_users.dto.UserDTO;
import com.worldcupticket.ms_users.exception.ResourceNotFoundException;
import com.worldcupticket.ms_users.exception.EmailAlreadyRegisteredException;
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
        User user = userRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("User", id));
        String email = request.email().trim();

        if (!email.equals(user.getEmail())) {
            userRepository.findByEmail(email).ifPresent(existing -> {
                if (!existing.getId().equals(id)) {
                    throw new EmailAlreadyRegisteredException(email);
                }
            });
            user.setEmail(email);
        }

        user.setName(request.name().trim());
        user.setLastName(request.lastName().trim());
        return UserDTO.from(userRepository.save(user));
    }

}
