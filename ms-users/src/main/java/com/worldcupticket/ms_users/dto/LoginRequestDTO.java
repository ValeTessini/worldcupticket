package com.worldcupticket.ms_users.dto;

import jakarta.validation.constraints.NotBlank;

// En el login solo se exige que vengan los campos: las reglas de formato
// (largo mínimo, etc.) se validan al registrarse, no al ingresar.
public record LoginRequestDTO(

    @NotBlank
    String email,

    @NotBlank
    String password

) {}
