package com.worldcupticket.ms_catalog.service.impl;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.worldcupticket.ms_catalog.domain.Match;
import com.worldcupticket.ms_catalog.domain.MatchSector;
import com.worldcupticket.ms_catalog.dto.MatchDTO;
import com.worldcupticket.ms_catalog.dto.MatchRequestDTO;
import com.worldcupticket.ms_catalog.dto.MatchSectorDTO;
import com.worldcupticket.ms_catalog.dto.StadiumDTO;
import com.worldcupticket.ms_catalog.dto.StadiumSectorDTO;
import com.worldcupticket.ms_catalog.dto.TeamDTO;
import com.worldcupticket.ms_catalog.exception.InvalidMatchException;
import com.worldcupticket.ms_catalog.exception.ResourceNotFoundException;
import com.worldcupticket.ms_catalog.repository.MatchRepository;
import com.worldcupticket.ms_catalog.service.MatchService;
import com.worldcupticket.ms_catalog.service.StadiumService;
import com.worldcupticket.ms_catalog.service.TeamService;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class MatchServiceImpl implements MatchService {

    private final MatchRepository matchRepository;
    private final TeamService teamService;
    private final StadiumService stadiumService;

    @Override
    public List<MatchDTO> getAllMatches() {
        return matchRepository.findAll().stream()
                .sorted(Comparator
                        .comparing(Match::getMatchNumber, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(Match::getDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toDTO)
                .toList();
    }

    @Override
    public List<MatchDTO> getMatchesByGroup(String group) {
        List<String> teamsIds = teamService.getTeamsByGroup(group).stream().map(TeamDTO::id).toList();
        List<Match> matches = matchRepository.findByLocalTeamIdInOrAwayTeamIdIn(teamsIds, teamsIds);
        return matches.stream()
                .sorted(Comparator
                        .comparing(Match::getMatchNumber, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(Match::getDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(this::toDTO)
                .toList();
    }

    @Override
    public MatchDTO getMatchById(String id) {
        return matchRepository.findById(id).map(this::toDTO).orElseThrow(() -> new ResourceNotFoundException("Match", id));
    }

    @Override
    public MatchDTO createMatch(MatchRequestDTO request) {
        validateRequest(request);
        Match match = new Match();
        applyRequest(match, request);
        return toDTO(matchRepository.save(match));
    }

    @Override
    public MatchDTO updateMatch(String id, MatchRequestDTO request) {
        validateRequest(request);
        Match match = findMatch(id);
        applyRequest(match, request);
        return toDTO(matchRepository.save(match));
    }

    @Override
    public MatchDTO setSalesEnabled(String id, boolean enabled) {
        Match match = findMatch(id);
        match.setSalesEnabled(enabled);
        return toDTO(matchRepository.save(match));
    }

    @Override
    public void deleteMatch(String id) {
        Match match = findMatch(id);
        matchRepository.delete(match);
    }

    /**
     * Reglas que no se pueden ver mirando solo el JSON: necesitan consultar datos.
     * La forma del pedido (campos obligatorios, precios positivos) ya la validó
     * @Valid en el controller antes de llegar acá.
     */
    private void validateRequest(MatchRequestDTO request) {
        StadiumDTO stadium = stadiumService.getStadiumById(request.stadiumId());
        teamService.getTeamById(request.localTeamId());
        teamService.getTeamById(request.awayTeamId());

        if (request.localTeamId().equals(request.awayTeamId())) {
            throw new InvalidMatchException("A team cannot play against itself");
        }

        Set<String> stadiumSectorIds = stadium.sectors().stream()
                .map(StadiumSectorDTO::id)
                .collect(Collectors.toSet());
        Set<String> pricedSectorIds = new HashSet<>();

        for (MatchSectorDTO sector : request.sectorsPrice()) {
            if (!stadiumSectorIds.contains(sector.sectorId())) {
                throw new InvalidMatchException(
                        "Sector '" + sector.sectorId() + "' does not belong to stadium '" + stadium.id() + "'");
            }
            if (!pricedSectorIds.add(sector.sectorId())) {
                throw new InvalidMatchException("Sector '" + sector.sectorId() + "' has more than one price");
            }
        }
    }

    private void applyRequest(Match match, MatchRequestDTO request) {
        match.setStadiumId(request.stadiumId());
        match.setLocalTeamId(request.localTeamId());
        match.setAwayTeamId(request.awayTeamId());
        match.setDate(request.date());
        match.setStage(request.stage());
        match.setSalesEnabled(request.salesEnabled() == null ? Boolean.TRUE : request.salesEnabled());
        match.setSectorsPrice(request.sectorsPrice() == null
                ? List.of()
                : request.sectorsPrice().stream()
                        .map(sector -> new MatchSector(sector.sectorId(), sector.price()))
                        .toList());
    }

    private Match findMatch(String id) {
        return matchRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Match", id));
    }

    private StadiumDTO getStadiumDTO(String stadiumId) {
        return stadiumService.getStadiumById(stadiumId);
    }

    private TeamDTO getTeamDTO(String teamId) {
        return teamService.getTeamById(teamId);
    }

    private MatchDTO toDTO(Match match) {
        return new MatchDTO(
            match.getId(),
            this.getStadiumDTO(match.getStadiumId()),
            match.getSectorsPrice().stream().map(sector -> new MatchSectorDTO(
                sector.getSectorId(),
                sector.getPrice()
            )).toList(),
            this.getTeamDTO(match.getLocalTeamId()),
            this.getTeamDTO(match.getAwayTeamId()),
            match.getDate(),
            match.getStage(),
            match.getSalesEnabled() == null ? Boolean.TRUE : match.getSalesEnabled(),
            match.getMatchNumber(),
            match.getLocalScore(),
            match.getAwayScore(),
            match.getLocalPenaltyScore(),
            match.getAwayPenaltyScore()
        );
    }
}
