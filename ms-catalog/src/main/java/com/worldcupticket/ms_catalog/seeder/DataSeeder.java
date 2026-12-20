package com.worldcupticket.ms_catalog.seeder;

import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.worldcupticket.ms_catalog.domain.Match;
import com.worldcupticket.ms_catalog.domain.Stadium;
import com.worldcupticket.ms_catalog.domain.StadiumSector;
import com.worldcupticket.ms_catalog.domain.Team;
import com.worldcupticket.ms_catalog.enums.MatchStage;
import com.worldcupticket.ms_catalog.enums.SectorType;
import com.worldcupticket.ms_catalog.enums.StadiumLayout;
import com.worldcupticket.ms_catalog.repository.MatchRepository;
import com.worldcupticket.ms_catalog.repository.StadiumRepository;
import com.worldcupticket.ms_catalog.repository.TeamRepository;

import lombok.AllArgsConstructor;

/**
 * Equipos, estadios y fixture/resultados oficiales del Mundial 2026.
 *
 * Resultados y horarios: FIFA (https://www.fifa.com/en/tournaments/mens/worldcup/
 * canadamexicousa2026/scores-fixtures?country=AR&wtw-filter=ALL), obtenidos
 * mediante la API publica api.fifa.com/api/v3/calendar/matches (idCompetition=17,
 * idSeason=285023) el 2026-12-20.
 * Precios: Scottish FA (ver {@link OfficialPriceTable}).
 *
 * El fixture vive en resources/fixtures/worldcup-2026.json. Al arrancar se
 * sincroniza contra la base existente conservando los IDs actuales de los
 * partidos para no romper ordenes/entradas historicas: los de grupos se buscan
 * por par de equipos y los de eliminacion directa usan IDs estables ko-*.
 */
@Component
@Order(1)
@AllArgsConstructor
public class DataSeeder implements CommandLineRunner {

    private static final String FIXTURE_RESOURCE = "fixtures/worldcup-2026.json";

    private static final String GENERAL_NORTE = "general-norte";
    private static final String GENERAL_SUR = "general-sur";
    private static final String PLATEA_CENTRAL = "platea-central";
    private static final String PALCO_VIP = "palco-vip";

    private static final String ESPECIAL_BAJO_NORTE = "especial-bajo-norte";
    private static final String PALCOS_NORTE = "palcos-norte";
    private static final String SUPERIOR_NORTE = "superior-norte";
    private static final String ESPECIAL_BAJO_SUR = "especial-bajo-sur";
    private static final String PALCOS_SUR = "palcos-sur";
    private static final String SUPERIOR_SUR = "superior-sur";
    private static final String ESPECIAL_BAJO_OESTE = "especial-bajo-oeste";
    private static final String PALCOS_OESTE = "palcos-oeste";
    private static final String SUPERIOR_OESTE = "superior-oeste";
    private static final String ESPECIAL_BAJO_ESTE = "especial-bajo-este";
    private static final String PALCOS_ESTE = "palcos-este";
    private static final String SUPERIOR_ESTE = "superior-este";

    private static final Map<String, String> STADIUM_KEYS_BY_NAME = Map.ofEntries(
            Map.entry("Estadio Azteca", "azteca"),
            Map.entry("MetLife Stadium", "metlife"),
            Map.entry("AT&T Stadium", "att"),
            Map.entry("SoFi Stadium", "sofi"),
            Map.entry("Arrowhead Stadium", "arrowhead"),
            Map.entry("Levi's Stadium", "levis"),
            Map.entry("NRG Stadium", "nrg"),
            Map.entry("Lincoln Financial Field", "lincoln"),
            Map.entry("Mercedes-Benz Stadium", "mercedes"),
            Map.entry("Lumen Field", "lumen"),
            Map.entry("Hard Rock Stadium", "hardrock"),
            Map.entry("Gillette Stadium", "gillette"),
            Map.entry("BC Place", "bcplace"),
            Map.entry("Estadio BBVA", "bbva"),
            Map.entry("Estadio Akron", "akron"),
            Map.entry("BMO Field", "bmo"));

    private final TeamRepository teamRepository;
    private final StadiumRepository stadiumRepository;
    private final MatchRepository matchRepository;

    @Override
    public void run(String... args) throws Exception {
        Map<String, Team> teams = loadOrSeedTeams();
        Map<String, Stadium> stadiums = loadOrSeedStadiums();
        boolean needsFixtureSync = matchRepository.count() == 0
                || matchRepository.findAll().stream().noneMatch(match -> match.getMatchNumber() != null);
        if (needsFixtureSync) {
            syncOfficialMatches(teams, stadiums);
        }

        System.out.println("Seed listo: " + teamRepository.count() + " equipos, "
                + stadiumRepository.count() + " estadios, " + matchRepository.count() + " partidos.");
    }

    private Map<String, Team> loadOrSeedTeams() {
        if (teamRepository.count() == 0) {
            return seedTeams();
        }
        Map<String, Team> teams = new HashMap<>();
        teamRepository.findAll().forEach(team -> teams.put(team.getCountry(), team));
        return teams;
    }

    private Map<String, Stadium> loadOrSeedStadiums() {
        if (stadiumRepository.count() == 0) {
            return seedStadiums();
        }
        Map<String, Stadium> stadiums = new HashMap<>();
        for (Stadium stadium : stadiumRepository.findAll()) {
            String key = STADIUM_KEYS_BY_NAME.get(stadium.getName());
            if (key != null) {
                stadiums.put(key, stadium);
            }
        }
        return stadiums;
    }

    // ---------- EQUIPOS (48) ----------

    private Map<String, Team> seedTeams() {
        Map<String, Team> teams = new HashMap<>();

        team(teams, "Mexico", "mx", "A");
        team(teams, "Corea del Sur", "kr", "A");
        team(teams, "Sudafrica", "za", "A");
        team(teams, "Chequia", "cz", "A");

        team(teams, "Canada", "ca", "B");
        team(teams, "Suiza", "ch", "B");
        team(teams, "Qatar", "qa", "B");
        team(teams, "Bosnia y Herzegovina", "ba", "B");

        team(teams, "Brasil", "br", "C");
        team(teams, "Marruecos", "ma", "C");
        team(teams, "Escocia", "gb-sct", "C");
        team(teams, "Haiti", "ht", "C");

        team(teams, "Estados Unidos", "us", "D");
        team(teams, "Paraguay", "py", "D");
        team(teams, "Australia", "au", "D");
        team(teams, "Turquia", "tr", "D");

        team(teams, "Alemania", "de", "E");
        team(teams, "Ecuador", "ec", "E");
        team(teams, "Costa de Marfil", "ci", "E");
        team(teams, "Curazao", "cw", "E");

        team(teams, "Paises Bajos", "nl", "F");
        team(teams, "Japon", "jp", "F");
        team(teams, "Tunez", "tn", "F");
        team(teams, "Suecia", "se", "F");

        team(teams, "Belgica", "be", "G");
        team(teams, "Iran", "ir", "G");
        team(teams, "Egipto", "eg", "G");
        team(teams, "Nueva Zelanda", "nz", "G");

        team(teams, "España", "es", "H");
        team(teams, "Uruguay", "uy", "H");
        team(teams, "Arabia Saudita", "sa", "H");
        team(teams, "Cabo Verde", "cv", "H");

        team(teams, "Francia", "fr", "I");
        team(teams, "Senegal", "sn", "I");
        team(teams, "Noruega", "no", "I");
        team(teams, "Irak", "iq", "I");

        team(teams, "Argentina", "ar", "J");
        team(teams, "Austria", "at", "J");
        team(teams, "Argelia", "dz", "J");
        team(teams, "Jordania", "jo", "J");

        team(teams, "Portugal", "pt", "K");
        team(teams, "Colombia", "co", "K");
        team(teams, "Uzbekistan", "uz", "K");
        team(teams, "Republica Democratica del Congo", "cd", "K");

        team(teams, "Inglaterra", "gb-eng", "L");
        team(teams, "Croacia", "hr", "L");
        team(teams, "Panama", "pa", "L");
        team(teams, "Ghana", "gh", "L");

        return teams;
    }

    private void team(Map<String, Team> teams, String country, String flag, String group) {
        Team team = new Team();
        team.setCountry(country);
        team.setFlag(flag);
        team.setGroup(group);
        teams.put(country, teamRepository.save(team));
    }

    // ---------- ESTADIOS (16) ----------

    private Map<String, Stadium> seedStadiums() {
        Map<String, Stadium> stadiums = new HashMap<>();

        aztecaStadium(stadiums, "azteca", "Estadio Azteca", "Ciudad de Mexico", "Mexico", 80824);

        genericStadium(stadiums, "metlife", "MetLife Stadium", "East Rutherford", "Estados Unidos", 80663);
        genericStadium(stadiums, "att", "AT&T Stadium", "Arlington", "Estados Unidos", 70649);
        genericStadium(stadiums, "sofi", "SoFi Stadium", "Inglewood", "Estados Unidos", 70492);
        genericStadium(stadiums, "arrowhead", "Arrowhead Stadium", "Kansas City", "Estados Unidos", 69045);
        genericStadium(stadiums, "levis", "Levi's Stadium", "Santa Clara", "Estados Unidos", 68827);
        genericStadium(stadiums, "nrg", "NRG Stadium", "Houston", "Estados Unidos", 68777);
        genericStadium(stadiums, "lincoln", "Lincoln Financial Field", "Filadelfia", "Estados Unidos", 68324);
        genericStadium(stadiums, "mercedes", "Mercedes-Benz Stadium", "Atlanta", "Estados Unidos", 68239);
        genericStadium(stadiums, "lumen", "Lumen Field", "Seattle", "Estados Unidos", 66925);
        genericStadium(stadiums, "hardrock", "Hard Rock Stadium", "Miami Gardens", "Estados Unidos", 64478);
        genericStadium(stadiums, "gillette", "Gillette Stadium", "Foxborough", "Estados Unidos", 64146);
        genericStadium(stadiums, "bcplace", "BC Place", "Vancouver", "Canada", 52497);
        genericStadium(stadiums, "bbva", "Estadio BBVA", "Monterrey", "Mexico", 51243);
        genericStadium(stadiums, "akron", "Estadio Akron", "Guadalajara", "Mexico", 45664);
        genericStadium(stadiums, "bmo", "BMO Field", "Toronto", "Canada", 43036);

        return stadiums;
    }

    private void genericStadium(Map<String, Stadium> stadiums, String key, String name, String city,
            String country, int capacity) {

        int generalNorte = (int) (capacity * 0.32);
        int generalSur = (int) (capacity * 0.32);
        int plateaCentral = (int) (capacity * 0.28);
        int palcoVip = capacity - generalNorte - generalSur - plateaCentral;

        List<StadiumSector> sectors = List.of(
                sector(GENERAL_NORTE, "General Norte", generalNorte, SectorType.GENERAL),
                sector(GENERAL_SUR, "General Sur", generalSur, SectorType.GENERAL),
                sector(PLATEA_CENTRAL, "Platea Central", plateaCentral, SectorType.GENERAL),
                sector(PALCO_VIP, "Palco VIP", palcoVip, SectorType.VIP));

        saveStadium(stadiums, key, name, city, country, sectors, StadiumLayout.GENERIC);
    }

    private void aztecaStadium(Map<String, Stadium> stadiums, String key, String name, String city,
            String country, int capacity) {

        int especialBajoNorte = (int) (capacity * 0.03);
        int palcosNorte = (int) (capacity * 0.02);
        int superiorNorte = (int) (capacity * 0.06);

        int especialBajoSur = (int) (capacity * 0.03);
        int palcosSur = (int) (capacity * 0.02);
        int superiorSur = (int) (capacity * 0.06);

        int especialBajoOeste = (int) (capacity * 0.10);
        int palcosOeste = (int) (capacity * 0.06);
        int superiorOeste = (int) (capacity * 0.23);

        int especialBajoEste = (int) (capacity * 0.10);
        int palcosEste = (int) (capacity * 0.06);
        int superiorEste = capacity
                - especialBajoNorte - palcosNorte - superiorNorte
                - especialBajoSur - palcosSur - superiorSur
                - especialBajoOeste - palcosOeste - superiorOeste
                - especialBajoEste - palcosEste;

        List<StadiumSector> sectors = List.of(
                sector(ESPECIAL_BAJO_NORTE, "Especial Bajo Norte", especialBajoNorte, SectorType.GENERAL),
                sector(PALCOS_NORTE, "Palcos Norte", palcosNorte, SectorType.VIP),
                sector(SUPERIOR_NORTE, "Superior Norte", superiorNorte, SectorType.GENERAL),
                sector(ESPECIAL_BAJO_SUR, "Especial Bajo Sur", especialBajoSur, SectorType.GENERAL),
                sector(PALCOS_SUR, "Palcos Sur", palcosSur, SectorType.VIP),
                sector(SUPERIOR_SUR, "Superior Sur", superiorSur, SectorType.GENERAL),
                sector(ESPECIAL_BAJO_OESTE, "Especial Bajo Oeste", especialBajoOeste, SectorType.GENERAL),
                sector(PALCOS_OESTE, "Palcos Oeste", palcosOeste, SectorType.VIP),
                sector(SUPERIOR_OESTE, "Superior Oeste", superiorOeste, SectorType.GENERAL),
                sector(ESPECIAL_BAJO_ESTE, "Especial Bajo Este", especialBajoEste, SectorType.GENERAL),
                sector(PALCOS_ESTE, "Palcos Este", palcosEste, SectorType.VIP),
                sector(SUPERIOR_ESTE, "Superior Este", superiorEste, SectorType.GENERAL));

        saveStadium(stadiums, key, name, city, country, sectors, StadiumLayout.AZTECA);
    }

    private void saveStadium(Map<String, Stadium> stadiums, String key, String name, String city,
            String country, List<StadiumSector> sectors, StadiumLayout layout) {

        Stadium stadium = new Stadium();
        stadium.setName(name);
        stadium.setCity(city);
        stadium.setCountry(country);
        stadium.setSectors(sectors);
        stadium.setLayout(layout);

        stadiums.put(key, stadiumRepository.save(stadium));
    }

    private StadiumSector sector(String id, String name, int capacity, SectorType type) {
        StadiumSector sector = new StadiumSector();
        sector.setId(id);
        sector.setName(name);
        sector.setCapacity(capacity);
        sector.setType(type);
        return sector;
    }

    // ---------- FIXTURE Y RESULTADOS OFICIALES (104) ----------

    private void syncOfficialMatches(Map<String, Team> teams, Map<String, Stadium> stadiums) throws Exception {
        ObjectMapper objectMapper = new ObjectMapper();
        JsonNode root;
        try (InputStream in = new ClassPathResource(FIXTURE_RESOURCE).getInputStream()) {
            root = objectMapper.readTree(in);
        }
        JsonNode fixtures = root.path("matches");

        Map<String, Match> existingByPair = new HashMap<>();
        for (Match existing : matchRepository.findAll()) {
            boolean knockout = existing.getId() != null && existing.getId().startsWith("ko-");
            if (!knockout && existing.getLocalTeamId() != null && existing.getAwayTeamId() != null) {
                existingByPair.put(existing.getLocalTeamId() + "|" + existing.getAwayTeamId(), existing);
            }
        }

        List<Match> toSave = new ArrayList<>();
        for (JsonNode fixture : fixtures) {
            int matchNumber = fixture.path("matchNumber").asInt();
            Team localTeam = teams.get(fixture.path("home").asText());
            Team awayTeam = teams.get(fixture.path("away").asText());
            Stadium stadium = stadiums.get(fixture.path("stadium").asText());
            if (localTeam == null || awayTeam == null || stadium == null) {
                throw new IllegalStateException("Fixture oficial con equipo/estadio desconocido: " + fixture);
            }

            Match match;
            if (matchNumber >= 73) {
                String id = knockoutId(matchNumber);
                match = matchRepository.findById(id).orElse(null);
                if (match == null) {
                    match = new Match();
                    match.setId(id);
                }
            } else {
                match = existingByPair.get(localTeam.getId() + "|" + awayTeam.getId());
                if (match == null) {
                    match = new Match();
                }
            }

            match.setMatchNumber(matchNumber);
            match.setStadiumId(stadium.getId());
            match.setLocalTeamId(localTeam.getId());
            match.setAwayTeamId(awayTeam.getId());
            match.setDate(LocalDateTime.parse(fixture.path("date").asText()));
            match.setStage(MatchStage.valueOf(fixture.path("stage").asText()));
            match.setLocalScore(nullableInt(fixture, "localScore"));
            match.setAwayScore(nullableInt(fixture, "awayScore"));
            match.setLocalPenaltyScore(nullableInt(fixture, "localPenaltyScore"));
            match.setAwayPenaltyScore(nullableInt(fixture, "awayPenaltyScore"));
            if (match.getSalesEnabled() == null) {
                match.setSalesEnabled(Boolean.TRUE);
            }
            match.setSectorsPrice(OfficialPriceTable.pricesFor(stadium, fixture.path("priceTable").asText()));

            toSave.add(match);
        }

        if (!toSave.isEmpty()) {
            matchRepository.saveAll(toSave);
        }
    }

    private Integer nullableInt(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value == null || value.isNull() ? null : value.asInt();
    }

    private String knockoutId(int matchNumber) {
        if (matchNumber >= 73 && matchNumber <= 88) {
            return String.format("ko-r32-%02d", matchNumber - 72);
        }
        if (matchNumber <= 96) {
            return String.format("ko-r16-%02d", matchNumber - 88);
        }
        if (matchNumber <= 100) {
            return String.format("ko-qf-%02d", matchNumber - 96);
        }
        if (matchNumber <= 102) {
            return String.format("ko-sf-%02d", matchNumber - 100);
        }
        if (matchNumber == 103) {
            return "ko-third-01";
        }
        if (matchNumber == 104) {
            return "ko-final-01";
        }
        throw new IllegalArgumentException("Numero de partido FIFA fuera de rango: " + matchNumber);
    }
}
