package com.worldcupticket.ms_catalog.service.impl;

import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.worldcupticket.ms_catalog.domain.Stadium;
import com.worldcupticket.ms_catalog.domain.StadiumSector;
import com.worldcupticket.ms_catalog.dto.StadiumDTO;
import com.worldcupticket.ms_catalog.dto.StadiumSectorDTO;
import com.worldcupticket.ms_catalog.exception.ResourceNotFoundException;
import com.worldcupticket.ms_catalog.repository.StadiumRepository;
import com.worldcupticket.ms_catalog.service.StadiumService;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class StadiumServiceImpl implements StadiumService {

    private final StadiumRepository stadiumRepository;

    @Override
    public List<StadiumDTO> getAllStadiums() {
        return stadiumRepository.findAll().stream().map(this::toDTO).toList();
    }

    @Override
    public StadiumDTO getStadiumById(String id) {
        return stadiumRepository.findById(id).map(this::toDTO).orElseThrow(() -> new ResourceNotFoundException("Stadium", id));
    }

    @Override
    public StadiumDTO updateSectors(String id, List<StadiumSectorDTO> sectors) {
        Stadium stadium = stadiumRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Stadium not found"));

        stadium.setSectors(sectors == null ? List.of() : sectors.stream().map(this::toSector).toList());
        return toDTO(stadiumRepository.save(stadium));
    }

    private StadiumSector toSector(StadiumSectorDTO sector) {
        String sectorId = sector.id();
        if (sectorId == null || sectorId.isBlank()) {
            sectorId = slug(sector.name());
        }
        return new StadiumSector(sectorId, sector.name(), sector.capacity(), sector.type());
    }

    private String slug(String value) {
        String base = value == null ? "sector"
                : value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        return base.isBlank() ? "sector" : base;
    }

    private StadiumDTO toDTO(Stadium stadium) {
        return new StadiumDTO(
            stadium.getId(),
            stadium.getName(),
            stadium.getCity(),
            stadium.getCountry(),
            stadium.getSectors().stream().map(sector -> new StadiumSectorDTO(
                sector.getId(),
                sector.getName(),
                sector.getCapacity(),
                sector.getType()
            )).toList(),
            stadium.getLayout()
        );
    }

}
