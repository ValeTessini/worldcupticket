package com.worldcupticket.ms_sales.messaging;

import java.util.ArrayList;
import java.util.List;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.worldcupticket.ms_sales.config.MatchEventsConfig;
import com.worldcupticket.ms_sales.domain.Order;
import com.worldcupticket.ms_sales.enums.Status;
import com.worldcupticket.ms_sales.repository.OrderRepository;

import lombok.RequiredArgsConstructor;

@Component
@RequiredArgsConstructor
public class MatchUpdatedListener {

    private final OrderRepository orderRepository;
    private final OrderChangedPublisher orderChangedPublisher;
    private final ObjectMapper objectMapper;

    @RabbitListener(queues = MatchEventsConfig.MATCH_UPDATED_QUEUE)
    @Transactional(readOnly = true)
    public void onMatchUpdated(String payload) {
        try {
            JsonNode event = objectMapper.readTree(payload);
            String matchId = event.path("matchId").asText("");
            String action = event.path("action").asText("updated");
            String summary = event.path("summary").asText(matchId);
            if (matchId.isBlank()) {
                return;
            }

            List<String> changes = new ArrayList<>();
            JsonNode changesNode = event.path("changes");
            if (changesNode.isArray()) {
                changesNode.forEach(change -> {
                    String text = change.asText("");
                    if (!text.isBlank()) {
                        changes.add(text);
                    }
                });
            }

            List<Order> orders = orderRepository.findAll();
            for (Order order : orders) {
                if (order.getStatus() != Status.PENDING && order.getStatus() != Status.COMPLETED) {
                    continue;
                }
                if (order.getUserEmail() == null || order.getUserEmail().isBlank()) {
                    continue;
                }
                boolean affected = order.getItems().stream()
                    .anyMatch(item -> matchId.equals(item.getMatchId()));
                if (!affected) {
                    continue;
                }

                String subject = "Cambios en un partido de tu compra: " + summary;
                String body = buildBody(order, summary, action, changes);
                orderChangedPublisher.publish(order.getUserEmail(), subject, body);
            }
        } catch (Exception ex) {
            System.err.println("[ms-sales] Error procesando cambio de partido: " + ex.getMessage());
        }
    }

    private String buildBody(Order order, String summary, String action, List<String> changes) {
        String actionLabel = switch (action) {
            case "sales-paused" -> "tuvo sus ventas pausadas";
            case "sales-resumed" -> "tuvo sus ventas reanudadas";
            case "deleted" -> "fue eliminado del catálogo";
            default -> "fue modificado";
        };

        StringBuilder body = new StringBuilder();
        body.append("Hola,\n\n");
        body.append("El partido ").append(summary).append(" ").append(actionLabel)
                .append(" por un administrador.\n\n");

        if (changes.isEmpty()) {
            body.append("El administrador realizó cambios en los datos del partido.\n\n");
        } else {
            body.append("Qué cambió:\n");
            for (String change : changes) {
                body.append("- ").append(change).append('\n');
            }
            body.append('\n');
        }

        body.append("Tu orden #").append(order.getId())
                .append(" puede verse afectada. Revisá tu historial y tus entradas en WorldCupTicket.");
        return body.toString();
    }
}
