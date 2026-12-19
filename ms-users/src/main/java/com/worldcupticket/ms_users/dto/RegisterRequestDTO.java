package com.worldcupticket.ms_users.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegisterRequestDTO(

    @NotBlank @Size(max = 100)
    String name,

    @NotBlank @Size(max = 100)
    String lastName,

    @NotBlank @Email @Size(max = 255)
    String email,

    // max = 72: BCrypt ignora todo lo que pase de 72 bytes.
    @NotBlank @Size(min = 8, max = 72)
    String password

) {}
