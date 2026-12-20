package com.worldcupticket.ms_catalog.messaging;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.worldcupticket.ms_catalog.dto.MatchDTO;
import com.worldcupticket.ms_catalog.dto.MatchSectorDTO;
import com.worldcupticket.ms_catalog.dto.StadiumSectorDTO;
import com.worldcupticket.ms_catalog.enums.MatchStage;

/** Arma una descripcion legible de los cambios de un partido para notificar a los clientes. */
public final class MatchChangeDescriber {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private MatchChangeDescriber() {
    }

    public static String summary(MatchDTO match) {
        String teams = match.localTeam().country() + " vs " + match.awayTeam().country();
        if (match.stadium() == null || match.stadium().name() == null || match.stadium().name().isBlank()) {
            return teams;
        }
        return teams + " - " + match.stadium().name();
    }

    public static List<String> describe(MatchDTO before, MatchDTO after) {
        List<String> changes = new ArrayList<>();

        if (!before.localTeam().country().equals(after.localTeam().country())) {
            changes.add("Equipo local: " + before.localTeam().country() + " -> " + after.localTeam().country());
        }
        if (!before.awayTeam().country().equals(after.awayTeam().country())) {
            changes.add("Equipo visitante: " + before.awayTeam().country() + " -> " + after.awayTeam().country());
        }
        if (!formatDate(before.date()).equals(formatDate(after.date()))) {
            changes.add("Fecha y hora: " + formatDate(before.date()) + " -> " + formatDate(after.date()));
        }
        if (!before.stage().equals(after.stage())) {
            changes.add("Fase: " + stageLabel(before.stage()) + " -> " + stageLabel(after.stage()));
        }
        String beforeStadium = before.stadium().name();
        String afterStadium = after.stadium().name();
        if (!beforeStadium.equals(afterStadium)) {
            changes.add("Estadio: " + beforeStadium + " -> " + afterStadium);
        }
        boolean beforeSales = !Boolean.FALSE.equals(before.salesEnabled());
        boolean afterSales = !Boolean.FALSE.equals(after.salesEnabled());
        if (beforeSales != afterSales) {
            changes.add("Ventas: " + (beforeSales ? "activas" : "pausadas")
                    + " -> " + (afterSales ? "activas" : "pausadas"));
        }

        describePriceChanges(before, after, changes);
        return changes;
    }

    private static void describePriceChanges(MatchDTO before, MatchDTO after, List<String> changes) {
        Map<String, BigDecimal> beforePrices = new LinkedHashMap<>();
        for (MatchSectorDTO sector : before.sectorsPrice()) {
            beforePrices.put(sector.sectorId(), sector.price());
        }
        Map<String, BigDecimal> afterPrices = new LinkedHashMap<>();
        for (MatchSectorDTO sector : after.sectorsPrice()) {
            afterPrices.put(sector.sectorId(), sector.price());
        }

        Map<String, String> sectorNames = new LinkedHashMap<>();
        for (StadiumSectorDTO sector : before.stadium().sectors()) {
            sectorNames.put(sector.id(), sector.name());
        }
        for (StadiumSectorDTO sector : after.stadium().sectors()) {
            sectorNames.putIfAbsent(sector.id(), sector.name());
        }

        Set<String> sectorIds = new LinkedHashSet<>(sectorNames.keySet());
        sectorIds.addAll(beforePrices.keySet());
        sectorIds.addAll(afterPrices.keySet());

        for (String sectorId : sectorIds) {
            BigDecimal oldPrice = beforePrices.get(sectorId);
            BigDecimal newPrice = afterPrices.get(sectorId);
            String sectorName = sectorNames.getOrDefault(sectorId, sectorId);
            if (oldPrice != null && newPrice != null) {
                if (oldPrice.compareTo(newPrice) != 0) {
                    changes.add("Precio de " + sectorName + ": US$ " + formatPrice(oldPrice)
                            + " -> US$ " + formatPrice(newPrice));
                }
            } else if (newPrice != null) {
                changes.add("Se agrego precio para " + sectorName + ": US$ " + formatPrice(newPrice));
            } else {
                changes.add("Se quito el precio de " + sectorName + " (antes US$ " + formatPrice(oldPrice) + ")");
            }
        }
    }

    private static String formatDate(LocalDateTime date) {
        return date == null ? "sin fecha" : DATE_FORMAT.format(date);
    }

    private static String formatPrice(BigDecimal price) {
        return price.stripTrailingZeros().toPlainString();
    }

    private static String stageLabel(MatchStage stage) {
        return switch (stage) {
            case GROUP_STAGE -> "Fase de grupos";
            case ROUND_OF_32 -> "Dieciseisavos";
            case ROUND_OF_16 -> "Octavos";
            case QUARTER_FINALS -> "Cuartos de final";
            case SEMI_FINALS -> "Semifinales";
            case THIRD_PLACE -> "Tercer puesto";
            case FINAL -> "Final";
        };
    }
}
