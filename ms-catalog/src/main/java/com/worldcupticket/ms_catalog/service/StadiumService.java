package com.worldcupticket.ms_catalog.service;

import java.util.List;

import com.worldcupticket.ms_catalog.dto.StadiumDTO;
import com.worldcupticket.ms_catalog.dto.StadiumSectorDTO;

public interface StadiumService {

    List<StadiumDTO> getAllStadiums();
    StadiumDTO getStadiumById(String id);
    StadiumDTO updateSectors(String id, List<StadiumSectorDTO> sectors);

}
