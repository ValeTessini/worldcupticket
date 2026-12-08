package com.worldcupticket.ms_users.dto;

public record UpdateProfileRequestDTO(
    String name,
    String lastName,
    String email
) {}
