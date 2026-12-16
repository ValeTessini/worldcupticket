package com.worldcupticket.ms_sales.service.impl;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import com.worldcupticket.ms_sales.client.UserClient;
import com.worldcupticket.ms_sales.domain.Order;
import com.worldcupticket.ms_sales.domain.OrderItem;
import com.worldcupticket.ms_sales.dto.MatchCatalogDTO;
import com.worldcupticket.ms_sales.dto.OrderItemRequestDTO;
import com.worldcupticket.ms_sales.dto.OrderRequestDTO;
import com.worldcupticket.ms_sales.dto.OrderResponseDTO;
import com.worldcupticket.ms_sales.enums.Status;
import com.worldcupticket.ms_sales.exception.EmptyCartException;
import com.worldcupticket.ms_sales.exception.InvalidOrderStateException;
import com.worldcupticket.ms_sales.exception.MaxTicketsExceededException;
import com.worldcupticket.ms_sales.exception.ResourceNotFoundException;
import com.worldcupticket.ms_sales.exception.ResourceOwnershipException;
import com.worldcupticket.ms_sales.exception.SalesPausedException;
import com.worldcupticket.ms_sales.messaging.OrderEventPublisher;
import com.worldcupticket.ms_sales.repository.OrderRepository;
import com.worldcupticket.ms_sales.service.OrderItemService;
import com.worldcupticket.ms_sales.service.OrderService;
import com.worldcupticket.ms_sales.service.StockService;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final RestTemplate restTemplate;
    private final OrderRepository orderRepository;
    private final StockService stockService;
    private final OrderItemService orderItemService;
    private final UserClient userClient;
    private final OrderEventPublisher orderEventPublisher;

    @Value("${app.reservation-ttl-seconds:40}")
    private long reservationTtlSeconds;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @Override
	@Transactional
	public OrderResponseDTO createOrder(OrderRequestDTO orderRequestDTO, Long userId, String authorization) {

		List<OrderItemRequestDTO> cartItems = orderRequestDTO.items();
		if (cartItems == null || cartItems.isEmpty()) {
			throw new EmptyCartException();
		}

		int totalTickets = cartItems.stream().mapToInt(OrderItemRequestDTO::quantity).sum();
		if (totalTickets > 6) {
			throw new MaxTicketsExceededException();
		}

		for (OrderItemRequestDTO item : cartItems) {
			stockService.reserveStock(item.matchId(), item.sectorId(), item.quantity());
		}

		Map<String, MatchCatalogDTO> catalogByMatchId = cartItems.stream()
			.map(OrderItemRequestDTO::matchId)
			.distinct()
			.collect(Collectors.toMap(Function.identity(), this::getMatchFromCatalog));

		boolean salesPaused = catalogByMatchId.values().stream()
			.anyMatch(match -> Boolean.FALSE.equals(match.salesEnabled()));
		if (salesPaused) {
			throw new SalesPausedException();
		}

		String userEmail = userClient.getCurrentUserEmail(authorization);

	    Order order = new Order(userId, userEmail, List.of(), Status.PENDING, BigDecimal.ZERO);
	    List<OrderItem> orderItems = orderItemService.buildOrderItems(order, cartItems, catalogByMatchId);
		order.setItems(orderItems);
		order.setPrice(calculateTotalPrice(orderItems));
		order.setExpiresAt(LocalDateTime.now().plusSeconds(reservationTtlSeconds));

	    return OrderResponseDTO.from(orderRepository.save(order));
	}

	@Override
	public List<OrderResponseDTO> getOrdersByUserId(Long userId) {
		return orderRepository.findByUserId(userId).stream()
			.map(OrderResponseDTO::from)
			.toList();
	}

	@Override
	public OrderResponseDTO getOrderByOrderId(Long orderId, Long userId) {

	    Order order = findOrder(orderId);

		if(!order.getUserId().equals(userId)) {
            throw new ResourceOwnershipException("Order", orderId);
		}

	    return OrderResponseDTO.from(order);
	}

	@Override
	@Transactional
	public boolean completeOrder(Long orderId) {

	    Order order = findOrder(orderId);
	    if (order.getStatus() == Status.COMPLETED) {
	        return false;
	    }
	    if (order.getStatus() == Status.CANCELLED) {
	        for (OrderItem item : order.getItems()) {
	            stockService.reserveStock(item.getMatchId(), item.getSectorId(), item.getQuantity());
	        }
	    } else if (order.getStatus() != Status.PENDING) {
            throw new InvalidOrderStateException(orderId, order.getStatus(), Status.PENDING);
        }

		order.setStatus(Status.COMPLETED);
		orderRepository.save(order);

		String email = order.getUserEmail();
		if (email != null && !email.isBlank()) {
			String ticketUrl = trimTrailingSlash(frontendUrl) + "/tickets";
			List<String> ticketIds = order.getItems().stream()
				.flatMap(item -> IntStream.rangeClosed(1, item.getQuantity())
					.mapToObj(number -> item.getId() + "-" + number))
				.toList();
			orderEventPublisher.publishOrderConfirmed(order.getId(), email, "Cliente", ticketUrl, ticketIds);
		}

		return true;
	}

	@Override
	@Transactional
	public void cancelOrder(Long orderId) {
	    Order order = findOrder(orderId);
	    if (order.getStatus() == Status.CANCELLED) {
	        return;
	    }
	    if(order.getStatus() != Status.PENDING) {
            throw new InvalidOrderStateException(orderId, order.getStatus(), Status.PENDING);
        }

		for (OrderItem item : order.getItems()) {

			stockService.releaseStock(item.getMatchId(), item.getSectorId(), item.getQuantity());
		}

		order.setStatus(Status.CANCELLED);
		orderRepository.save(order);
	}

	private BigDecimal calculateTotalPrice(List<OrderItem> items) {

	    return items.stream()
						.map(item -> item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))
						.reduce(BigDecimal.ZERO, BigDecimal::add);

	}

	private Order findOrder(Long orderId) {
		return orderRepository.findById(orderId).orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
	}

	private MatchCatalogDTO getMatchFromCatalog(String matchId) {
	    String url = "http://ms-catalog/api/catalog/matches/" + matchId;
	    try {
	        return restTemplate.getForObject(url, MatchCatalogDTO.class);
	    } catch (HttpClientErrorException.NotFound e) {
	        throw new ResourceNotFoundException("Match", matchId);
	    }
	}

	private String trimTrailingSlash(String value) {
		if (value == null) {
			return "";
		}
		return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
	}

}
