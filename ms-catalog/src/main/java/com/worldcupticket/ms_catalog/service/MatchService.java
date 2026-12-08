package com.worldcupticket.ms_catalog.service;

import java.util.List;

import com.worldcupticket.ms_catalog.dto.MatchDTO;
import com.worldcupticket.ms_catalog.dto.MatchRequestDTO;

public interface MatchService {

    List<MatchDTO> getAllMatches();
    List<MatchDTO> getMatchesByGroup(String group);
    MatchDTO getMatchById(String id);
    MatchDTO createMatch(MatchRequestDTO request);
    MatchDTO updateMatch(String id, MatchRequestDTO request);
    MatchDTO setSalesEnabled(String id, boolean enabled);
    void deleteMatch(String id);

}
