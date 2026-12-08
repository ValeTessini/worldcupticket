package com.worldcupticket.ms_users.service;

import com.worldcupticket.ms_users.dto.UpdateProfileRequestDTO;
import com.worldcupticket.ms_users.dto.UserDTO;

public interface UserService {

    UserDTO getUserById(Long id);
    UserDTO updateProfile(Long id, UpdateProfileRequestDTO request);

}
