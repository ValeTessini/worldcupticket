package com.worldcupticket.ms_sales.scheduler;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.worldcupticket.ms_sales.domain.Order;
import com.worldcupticket.ms_sales.enums.Status;
import com.worldcupticket.ms_sales.repository.OrderRepository;
import com.worldcupticket.ms_sales.service.OrderService;

import lombok.AllArgsConstructor;

@Component
@AllArgsConstructor
public class OrderExpirationScheduler {

    private static final Logger log = LoggerFactory.getLogger(OrderExpirationScheduler.class);

    private final OrderRepository orderRepository;
    private final OrderService orderService;

    /**
     * Cancela las órdenes PENDING vencidas y libera su stock.
     *
     * Sin @Transactional a propósito: cada cancelOrder() abre su propia transacción.
     * Si todo el loop compartiera una sola, una orden que falla marcaría la
     * transacción como rollback-only y se desharían TODAS las cancelaciones del
     * ciclo, aunque la excepción se atrape.
     */
    @Scheduled(fixedRate = 5000) // cada 5 s: la reserva dura 40 s (RESERVATION_TTL_SECONDS)
    public void checkOrderExpiration() {
        List<Order> expiredOrders = orderRepository.findByStatusAndExpiresAtBefore(Status.PENDING, LocalDateTime.now());

        for (Order order : expiredOrders) {
            try {
                orderService.cancelOrder(order.getId());
                log.info("Order {} expired and was cancelled", order.getId());
            } catch (RuntimeException ex) {
                // Una orden problemática no debe frenar al resto; se reintenta en el próximo ciclo.
                log.error("Could not cancel expired order {}", order.getId(), ex);
            }
        }
    }
}
