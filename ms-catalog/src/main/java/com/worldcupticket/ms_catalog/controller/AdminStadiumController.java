package com.worldcupticket.ms_catalog.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.worldcupticket.ms_catalog.dto.StadiumDTO;
import com.worldcupticket.ms_catalog.dto.StadiumSectorDTO;
import com.worldcupticket.ms_catalog.service.StadiumService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.AllArgsConstructor;

@RestController
@AllArgsConstructor
@RequestMapping("/api/catalog/admin/stadiums")
public class AdminStadiumController {

    private final StadiumService stadiumService;

    @PutMapping("/{id}/sectors")
    public ResponseEntity<StadiumDTO> updateSectors(@PathVariable String id,
            // El body es una lista: @Valid va DENTRO del genérico para validar cada sector,
            // y @NotEmpty evita que un [] borre todos los sectores del estadio.
            @RequestBody @NotEmpty List<@Valid StadiumSectorDTO> sectors) {
        return ResponseEntity.ok(stadiumService.updateSectors(id, sectors));
    }
}
