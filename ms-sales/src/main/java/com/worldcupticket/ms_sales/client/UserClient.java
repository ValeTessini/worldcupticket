package com.worldcupticket.ms_sales.client;

import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import com.worldcupticket.ms_sales.dto.UserDTO;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class UserClient {

    private final RestTemplate restTemplate;

    public String getCurrentUserEmail(String authorization) {
        HttpHeaders headers = new HttpHeaders();
        if (authorization != null && !authorization.isBlank()) {
            headers.set(HttpHeaders.AUTHORIZATION, authorization);
        }

        ResponseEntity<UserDTO> response = restTemplate.exchange(
                "http://ms-users/api/users/me",
                HttpMethod.GET,
                new HttpEntity<>(headers),
                UserDTO.class);

        UserDTO user = response.getBody();
        return user != null ? user.email() : null;
    }
}
