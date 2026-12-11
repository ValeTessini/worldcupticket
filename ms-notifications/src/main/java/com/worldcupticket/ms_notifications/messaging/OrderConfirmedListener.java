package com.worldcupticket.ms_notifications.messaging;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.worldcupticket.ms_notifications.service.NotificationService;

@Component
public class OrderConfirmedListener {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    public OrderConfirmedListener(NotificationService notificationService) {
        this.notificationService = notificationService;
        this.objectMapper = new ObjectMapper();
    }

    @RabbitListener(queues = "order.confirmed.queue")
    public void onOrderConfirmed(String payload) {
        try {
            JsonNode event = objectMapper.readTree(payload);
            String orderId = event.path("orderId").asText();
            String email = event.path("email").asText();
            String customer = event.path("customerName").asText("Cliente");
            String ticketUrl = event.path("ticketUrl").asText("https://worldcupticket.local/ticket/" + orderId);

            List<String> ticketIds = new ArrayList<>();
            JsonNode tickets = event.path("tickets");
            if (tickets.isArray()) {
                tickets.forEach(ticket -> ticketIds.add(ticket.asText()));
            }
            if (ticketIds.isEmpty()) {
                ticketIds.add("order-" + orderId);
            }

            Map<String, byte[]> attachments = new LinkedHashMap<>();
            for (int i = 0; i < ticketIds.size(); i++) {
                String ticketId = ticketIds.get(i);
                byte[] qrImage = notificationService.generateQr(
                        "order:" + orderId + ";ticket:" + ticketId + ";email:" + email);
                attachments.put("ticket-" + (i + 1) + "-qr.png", qrImage);
            }

            notificationService.sendMail(email,
                    "Your WorldCupTicket order is confirmed",
                    "Hola " + customer + ",\n\nTu orden " + orderId + " está confirmada. "
                            + "Adjuntamos " + ticketIds.size() + " código(s) QR. Visita: " + ticketUrl,
                    attachments);

            System.out.println("[ms-notifications] Order confirmed event processed for orderId=" + orderId);
        } catch (Exception ex) {
            System.err.println("[ms-notifications] Failed to process order confirmed event: " + ex.getMessage());
            ex.printStackTrace();
        }
    }
}
