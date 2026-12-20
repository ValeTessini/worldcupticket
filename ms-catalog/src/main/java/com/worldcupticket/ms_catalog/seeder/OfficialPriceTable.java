package com.worldcupticket.ms_catalog.seeder;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import com.worldcupticket.ms_catalog.domain.MatchSector;
import com.worldcupticket.ms_catalog.domain.Stadium;
import com.worldcupticket.ms_catalog.domain.StadiumSector;
import com.worldcupticket.ms_catalog.enums.SectorType;

/**
 * Precios oficiales de referencia publicados por la Scottish FA para la
 * asignacion de la Participating Member Association (PMA) de Escocia en el
 * Mundial 2026. Se usan las cuatro categorias de la fuente (Cat 1 a Cat 4)
 * como tiers de precio por sector.
 *
 * Fuente: https://www.scottishfa.co.uk/en/supporters-tickets/ticket-information/2026-world-cup-ticket-information
 *
 * La fuente publica las cuatro categorias para los tres partidos de Escocia
 * en fase de grupos y precios por ronda para eliminacion directa. Ningun
 * estadio tiene precio oficial sector por sector, asi que cada sector se
 * aproxima segun los sectores similares de la misma categoria:
 *   Cat 1 -> Palcos / Palco VIP (premium)
 *   Cat 2 -> Especial Bajo / Platea Central (preferencial)
 *   Cat 3 -> General Norte / Superior lateral Oeste-Este (general estandar)
 *   Cat 4 -> General Sur / Superior cabecera Norte-Sur (entry economico)
 * Cualquier sector GENERAL no contemplado usa Cat 3 como aproximacion.
 *
 * El resto de los partidos de grupos usa GROUP_BASE (la fila base de grupos
 * de la misma fuente: Haiti v Scotland) porque la fuente no detalla esos
 * partidos.
 */
public final class OfficialPriceTable {

    public static final String PRICE_SOURCE_URL =
            "https://www.scottishfa.co.uk/en/supporters-tickets/ticket-information/2026-world-cup-ticket-information";

    private static final Map<String, BigDecimal[]> TABLES = Map.ofEntries(
            Map.entry("GROUP_BASE", row(500, 400, 180, 60)),
            Map.entry("GROUP_SCOTLAND_1", row(500, 400, 180, 60)),   // Haiti v Scotland
            Map.entry("GROUP_SCOTLAND_2", row(600, 430, 220, 60)),   // Scotland v Morocco
            Map.entry("GROUP_SCOTLAND_3", row(700, 500, 265, 60)),   // Scotland v Brazil
            Map.entry("ROUND_OF_32", row(610, 490, 235, 60)),
            Map.entry("ROUND_OF_16", row(770, 605, 295, 60)),
            Map.entry("QUARTER_FINALS", row(1440, 1015, 680, 60)),
            Map.entry("SEMI_FINALS", row(3170, 2440, 920, 60)),
            Map.entry("THIRD_PLACE", row(1125, 865, 455, 60)),
            Map.entry("FINAL", row(8680, 5575, 4185, 60)));

    private OfficialPriceTable() {
    }

    public static List<MatchSector> pricesFor(Stadium stadium, String tableName) {
        BigDecimal[] prices = TABLES.getOrDefault(tableName, TABLES.get("GROUP_BASE"));
        return stadium.getSectors().stream()
                .map(sector -> new MatchSector(sector.getId(), prices[tierIndexForSimilarSector(sector)]))
                .toList();
    }

    private static int tierIndexForSimilarSector(StadiumSector sector) {
        if (sector.getType() == SectorType.VIP) {
            return 0; // Cat 1 - Supporters Premier Tier (Palcos / Palco VIP)
        }
        String id = sector.getId();
        if (id.startsWith("especial-bajo") || "platea-central".equals(id)) {
            return 1; // Cat 2 - Supporters Standard Tier (preferencial)
        }
        if ("general-norte".equals(id)) {
            return 2; // Cat 3 - Supporters Value Tier (general lateral/estandar)
        }
        if ("general-sur".equals(id)) {
            return 3; // Cat 4 - Supporters Entry Tier (general economico)
        }
        // Estadio Azteca: laterales oeste/este a Cat 3 y cabeceras norte/sur a Cat 4.
        if ("superior-oeste".equals(id) || "superior-este".equals(id)) {
            return 2;
        }
        if ("superior-norte".equals(id) || "superior-sur".equals(id)) {
            return 3;
        }
        // Aproximacion por similitud para cualquier otro sector GENERAL.
        return 2;
    }

    private static BigDecimal[] row(int cat1, int cat2, int cat3, int cat4) {
        return new BigDecimal[] {
                BigDecimal.valueOf(cat1),
                BigDecimal.valueOf(cat2),
                BigDecimal.valueOf(cat3),
                BigDecimal.valueOf(cat4)
        };
    }
}
