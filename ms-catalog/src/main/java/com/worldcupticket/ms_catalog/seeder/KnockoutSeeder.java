package com.worldcupticket.ms_catalog.seeder;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import com.worldcupticket.ms_catalog.domain.Match;
import com.worldcupticket.ms_catalog.domain.MatchSector;
import com.worldcupticket.ms_catalog.domain.Stadium;
import com.worldcupticket.ms_catalog.domain.StadiumSector;
import com.worldcupticket.ms_catalog.domain.Team;
import com.worldcupticket.ms_catalog.enums.MatchStage;
import com.worldcupticket.ms_catalog.enums.SectorType;
import com.worldcupticket.ms_catalog.repository.MatchRepository;
import com.worldcupticket.ms_catalog.repository.StadiumRepository;
import com.worldcupticket.ms_catalog.repository.TeamRepository;

import lombok.RequiredArgsConstructor;

@Component
@Order(2)
@RequiredArgsConstructor
public class KnockoutSeeder implements CommandLineRunner {

    private static final int TARGET_KNOCKOUT_MATCHES = 32;

    private final TeamRepository teamRepository;
    private final StadiumRepository stadiumRepository;
    private final MatchRepository matchRepository;

    @Override
    public void run(String... args) {
        long existingKnockout = matchRepository.findAll().stream()
                .filter(match -> match.getId() != null && match.getId().startsWith("ko-"))
                .count();
        if (existingKnockout >= TARGET_KNOCKOUT_MATCHES) {
            return;
        }

        List<Team> teams = qualifiedTeams();
        List<Stadium> stadiums = stadiumRepository.findAll().stream()
                .sorted(Comparator.comparing(Stadium::getName))
                .toList();

        if (teams.size() < 32 || stadiums.isEmpty()) {
            return;
        }

        List<Match> matches = new ArrayList<>();
        List<Team> round32Teams = teams.subList(0, 32);
        List<Team> round16Teams = round32Teams.subList(0, 16);
        List<Team> quarterTeams = round16Teams.subList(0, 8);
        List<Team> semiTeams = quarterTeams.subList(0, 4);

        addRound(matches, stadiums, "ko-r32", MatchStage.ROUND_OF_32, round32Teams,
                LocalDateTime.of(2026, 6, 28, 15, 0), 3, 3, 3);

        addRound(matches, stadiums, "ko-r16", MatchStage.ROUND_OF_16, round16Teams,
                LocalDateTime.of(2026, 7, 4, 15, 0), 2, 4, 2);

        addRound(matches, stadiums, "ko-qf", MatchStage.QUARTER_FINALS, quarterTeams,
                LocalDateTime.of(2026, 7, 9, 16, 0), 2, 4, 2);

        addRound(matches, stadiums, "ko-sf", MatchStage.SEMI_FINALS, semiTeams,
                LocalDateTime.of(2026, 7, 14, 18, 0), 1, 0, 1);

        Stadium finalStadium = stadiums.stream().filter(stadium -> "metlife".equals(stadium.getId()))
                .findFirst().orElse(stadiums.get(stadiums.size() - 1));
        Stadium thirdStadium = stadiums.stream().filter(stadium -> "att".equals(stadium.getId()))
                .findFirst().orElse(stadiums.get(stadiums.size() - 1));

        addIfMissing(matches, "ko-third-01", thirdStadium, semiTeams.get(2), semiTeams.get(3),
                LocalDateTime.of(2026, 7, 18, 16, 0), MatchStage.THIRD_PLACE);
        addIfMissing(matches, "ko-final-01", finalStadium, semiTeams.get(0), semiTeams.get(1),
                LocalDateTime.of(2026, 7, 19, 16, 0), MatchStage.FINAL);

        if (!matches.isEmpty()) {
            matchRepository.saveAll(matches);
        }

        System.out.println("Fixture knockout: " + matchRepository.count() + " partidos totales.");
    }

    private List<Team> qualifiedTeams() {
        List<Team> all = teamRepository.findAll().stream()
                .sorted(Comparator.comparing(Team::getGroup, Comparator.nullsLast(String::compareTo))
                        .thenComparing(Team::getCountry))
                .toList();

        Map<String, List<Team>> byGroup = all.stream()
                .filter(team -> team.getGroup() != null)
                .collect(Collectors.groupingBy(Team::getGroup, LinkedHashMap::new, Collectors.toList()));

        List<Team> qualified = new ArrayList<>();
        for (List<Team> groupTeams : byGroup.values()) {
            groupTeams.stream().limit(2).forEach(qualified::add);
        }
        for (Team team : all) {
            if (qualified.size() >= 32) {
                break;
            }
            if (!qualified.contains(team)) {
                qualified.add(team);
            }
        }
        return qualified;
    }

    private void addRound(List<Match> matches, List<Stadium> stadiums, String prefix, MatchStage stage,
            List<Team> teams, LocalDateTime start, int matchesPerDay, int hourStep, int stadiumOffset) {
        for (int i = 0; i < teams.size() / 2; i++) {
            LocalDateTime date = start.plusDays(i / matchesPerDay)
                    .plusHours((long) (i % matchesPerDay) * hourStep);
            Stadium stadium = stadiums.get((i + stadiumOffset) % stadiums.size());
            addIfMissing(matches, prefix + "-" + String.format("%02d", i + 1), stadium,
                    teams.get(i * 2), teams.get(i * 2 + 1), date, stage);
        }
    }

    private void addIfMissing(List<Match> matches, String id, Stadium stadium, Team local, Team away,
            LocalDateTime date, MatchStage stage) {
        if (matchRepository.existsById(id)) {
            return;
        }

        Match match = new Match();
        match.setId(id);
        match.setStadiumId(stadium.getId());
        match.setLocalTeamId(local.getId());
        match.setAwayTeamId(away.getId());
        match.setDate(date);
        match.setStage(stage);
        match.setSalesEnabled(Boolean.TRUE);
        match.setSectorsPrice(buildPrices(stadium, stage));
        matches.add(match);
    }

    private List<MatchSector> buildPrices(Stadium stadium, MatchStage stage) {
        BigDecimal base = switch (stage) {
            case ROUND_OF_32 -> BigDecimal.valueOf(180);
            case ROUND_OF_16 -> BigDecimal.valueOf(240);
            case QUARTER_FINALS -> BigDecimal.valueOf(320);
            case SEMI_FINALS -> BigDecimal.valueOf(450);
            case THIRD_PLACE -> BigDecimal.valueOf(260);
            case FINAL -> BigDecimal.valueOf(700);
            default -> BigDecimal.valueOf(120);
        };

        return stadium.getSectors().stream()
                .map(sector -> new MatchSector(sector.getId(), base.multiply(priceMultiplier(sector))))
                .toList();
    }

    private BigDecimal priceMultiplier(StadiumSector sector) {
        if (sector.getType() == SectorType.VIP) {
            return BigDecimal.valueOf(6);
        }
        if (sector.getId().startsWith("especial-bajo") || "platea-central".equals(sector.getId())) {
            return BigDecimal.valueOf(2);
        }
        return BigDecimal.ONE;
    }
}
