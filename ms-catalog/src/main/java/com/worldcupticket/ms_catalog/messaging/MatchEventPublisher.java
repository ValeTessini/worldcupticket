package com.worldcupticket.ms_catalog.messaging;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.worldcupticket.ms_catalog.config.MatchEventConfig;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class MatchEventPublisher {

    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper;

    public void publishMatchChanged(String matchId, String action, String summary, List<String> changes) {
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("matchId", matchId);
        event.put("action", action);
        event.put("summary", summary);
        event.put("changes", changes == null ? List.of() : changes);
        try {
            rabbitTemplate.convertAndSend(
                MatchEventConfig.MATCH_UPDATED_EXCHANGE,
                "match.updated",
                objectMapper.writeValueAsString(event));
        } catch (Exception ex) {
            System.err.println("[ms-catalog] No se pudo publicar cambio de partido: " + ex.getMessage());
        }
    }
}
