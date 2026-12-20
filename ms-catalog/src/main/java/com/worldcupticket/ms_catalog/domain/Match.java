package com.worldcupticket.ms_catalog.domain;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import com.worldcupticket.ms_catalog.enums.MatchStage;

import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Document(collection = "matches")
@NoArgsConstructor
@AllArgsConstructor
@Getter
@Setter
public class Match {

    @Id
    private String id;
    private String stadiumId;
    private List<MatchSector> sectorsPrice;
    private String localTeamId;
    private String awayTeamId;
    private LocalDateTime date;
    private MatchStage stage;
    private Boolean salesEnabled = Boolean.TRUE;
    private Integer matchNumber;
    private Integer localScore;
    private Integer awayScore;
    private Integer localPenaltyScore;
    private Integer awayPenaltyScore;

    public Match(String id, String stadiumId, List<MatchSector> sectorsPrice, String localTeamId, String awayTeamId,
            LocalDateTime date, MatchStage stage) {
        this.id = id;
        this.stadiumId = stadiumId;
        this.sectorsPrice = sectorsPrice;
        this.localTeamId = localTeamId;
        this.awayTeamId = awayTeamId;
        this.date = date;
        this.stage = stage;
        this.salesEnabled = Boolean.TRUE;
    }

}
