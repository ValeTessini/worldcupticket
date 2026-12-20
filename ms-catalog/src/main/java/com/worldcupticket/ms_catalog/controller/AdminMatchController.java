package com.worldcupticket.ms_catalog.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.worldcupticket.ms_catalog.dto.MatchDTO;
import com.worldcupticket.ms_catalog.dto.MatchRequestDTO;
import com.worldcupticket.ms_catalog.dto.SalesStatusDTO;
import com.worldcupticket.ms_catalog.messaging.MatchChangeDescriber;
import com.worldcupticket.ms_catalog.messaging.MatchEventPublisher;
import com.worldcupticket.ms_catalog.service.MatchService;

import jakarta.validation.Valid;
import lombok.AllArgsConstructor;

@RestController
@AllArgsConstructor
@RequestMapping("/api/catalog/admin/matches")
public class AdminMatchController {

    private final MatchService matchService;
    private final MatchEventPublisher matchEventPublisher;

    @PostMapping
    public ResponseEntity<MatchDTO> createMatch(@Valid @RequestBody MatchRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.createMatch(request));
    }

    @PutMapping("/{id}")
    public ResponseEntity<MatchDTO> updateMatch(@PathVariable String id, @Valid @RequestBody MatchRequestDTO request) {
        MatchDTO before = matchService.getMatchById(id);
        MatchDTO updated = matchService.updateMatch(id, request);
        List<String> changes = MatchChangeDescriber.describe(before, updated);
        if (!changes.isEmpty()) {
            matchEventPublisher.publishMatchChanged(
                    id, "updated", MatchChangeDescriber.summary(updated), changes);
        }
        return ResponseEntity.ok(updated);
    }

    @PatchMapping("/{id}/sales")
    public ResponseEntity<MatchDTO> setSalesEnabled(@PathVariable String id, @Valid @RequestBody SalesStatusDTO request) {
        MatchDTO before = matchService.getMatchById(id);
        MatchDTO updated = matchService.setSalesEnabled(id, request.enabled());
        List<String> changes = MatchChangeDescriber.describe(before, updated);
        if (changes.isEmpty()) {
            changes = List.of(request.enabled() ? "Ventas: reanudadas" : "Ventas: pausadas");
        }
        matchEventPublisher.publishMatchChanged(
                id, request.enabled() ? "sales-resumed" : "sales-paused",
                MatchChangeDescriber.summary(updated), changes);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteMatch(@PathVariable String id) {
        MatchDTO before = matchService.getMatchById(id);
        matchService.deleteMatch(id);
        matchEventPublisher.publishMatchChanged(
                id, "deleted", MatchChangeDescriber.summary(before),
                List.of("El partido fue eliminado del catálogo."));
        return ResponseEntity.noContent().build();
    }
}
