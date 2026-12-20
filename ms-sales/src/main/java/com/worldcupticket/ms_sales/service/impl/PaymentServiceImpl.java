package com.worldcupticket.ms_sales.service.impl;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.mercadopago.client.payment.PaymentClient;
import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.payment.Payment;
import com.mercadopago.resources.preference.Preference;
import com.worldcupticket.ms_sales.dto.OrderItemResponseDTO;
import com.worldcupticket.ms_sales.dto.OrderResponseDTO;
import com.worldcupticket.ms_sales.dto.PaymentResponseDTO;
import com.worldcupticket.ms_sales.enums.OrderCompletionOutcome;
import com.worldcupticket.ms_sales.exception.PaymentUnavailableException;
import com.worldcupticket.ms_sales.service.OrderService;
import com.worldcupticket.ms_sales.service.PaymentService;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class PaymentServiceImpl implements PaymentService {

	private static final Logger log = LoggerFactory.getLogger(PaymentServiceImpl.class);

	private final OrderService orderService;

	@Value("${app.public-url}")
	private String publicUrl;

	@Value("${app.frontend-url}")
	private String frontendUrl;

	@Value("${app.back-url:}")
	private String backUrl;

	@Value("${app.currency:ARS}")
	private String currency;

	@Value("${app.usd-to-ars-rate:1000}")
	private BigDecimal usdToArsRate;

	@Value("${app.mercadopago.sandbox:true}")
	private boolean sandbox;

	@Override
	@CircuitBreaker(name = "mercadoPagoCB", fallbackMethod = "createPaymentPreferenceFallback")
	public PaymentResponseDTO createPaymentPreference(OrderResponseDTO order) throws MPException, MPApiException {

		List<PreferenceItemRequest> items = order.items().stream()
				.map(this::toPreferenceItemRequest)
				.toList();

		String frontend = trimTrailingSlash(
				backUrl == null || backUrl.isBlank() ? frontendUrl : backUrl);

		PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
				.success(frontend + "/payment/success")
				.failure(frontend + "/payment/failure")
				.pending(frontend + "/payment/pending")
				.build();

		String notificationUrl = trimTrailingSlash(publicUrl) + "/api/sales/payments/webhooks/mercadopago";

		PreferenceRequest preferenceRequest = PreferenceRequest.builder()
				.items(items)
				.backUrls(backUrls)
				.externalReference(order.id().toString())
				.notificationUrl(notificationUrl)
				.build();

		Preference preference = new PreferenceClient().create(preferenceRequest);

		String initPoint = sandbox ? preference.getSandboxInitPoint() : preference.getInitPoint();
		if (initPoint == null || initPoint.isBlank()) {
			initPoint = preference.getInitPoint();
		}

		return new PaymentResponseDTO(initPoint);
	}

	private PaymentResponseDTO createPaymentPreferenceFallback(OrderResponseDTO order, Throwable throwable) {
		throw new PaymentUnavailableException();
	}

	private PreferenceItemRequest toPreferenceItemRequest(OrderItemResponseDTO item) {
		return PreferenceItemRequest.builder()
				.id(item.matchId() + ":" + item.sectorId())
				.title("Partido " + item.matchId() + " - Sector " + item.sectorId())
				.quantity(item.quantity())
				.unitPrice(item.unitPrice().multiply(usdToArsRate))
				.currencyId(currency)
				.build();
	}

	@Override
	public void processMercadoPagoWebHook(Map<String, Object> payload) throws MPException, MPApiException {
		Object typeValue = payload.get("type") != null ? payload.get("type") : payload.get("topic");
		String type = typeValue != null ? typeValue.toString() : "";

		if (!"payment".equals(type)) {
			return;
		}

		Object dataValue = payload.get("data");
		if (!(dataValue instanceof Map<?, ?> data)) {
			return;
		}

		Object idValue = data.get("id");
		if (idValue == null) {
			return;
		}

		Long paymentId = idValue instanceof Number number
				? number.longValue()
				: Long.parseLong(idValue.toString());

		PaymentClient paymentClient = new PaymentClient();
		Payment payment = paymentClient.get(paymentId);

		String externalReference = payment.getExternalReference();
		if (externalReference == null || externalReference.isBlank()) {
			return;
		}

		Long orderId = Long.parseLong(externalReference);
		String status = payment.getStatus();

		if ("approved".equals(status)) {
			OrderCompletionOutcome outcome = orderService.completeOrder(orderId);
			if (outcome == OrderCompletionOutcome.REJECTED_NEEDS_REFUND) {
				// Se deja registrado antes de llamar a MP: si el refund falla, la
				// orden queda CANCELLED con el pago identificado y reembolso pendiente.
				orderService.markRefundPending(orderId, paymentId);
				try {
					paymentClient.refund(paymentId);
					orderService.markRefunded(orderId, paymentId);
				} catch (MPException | MPApiException ex) {
					log.error("No se pudo reembolsar el pago {} de la orden {}: {}", paymentId, orderId,
							ex.getMessage());
					throw ex;
				}
			}
		} else if ("rejected".equals(status) || "cancelled".equals(status)) {
			orderService.cancelOrder(orderId);
		}
	}

	private String trimTrailingSlash(String value) {
		if (value == null) {
			return "";
		}
		return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
	}

}
