package com.worldcupticket.ms_sales.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.worldcupticket.ms_sales.security.WebhookSignatureValidator;
import com.worldcupticket.ms_sales.service.PaymentService;

import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/sales/payments/webhooks")
@AllArgsConstructor
public class PaymentWebHookController {

    private final PaymentService paymentService;
    private final WebhookSignatureValidator webhookSignatureValidator;

    @PostMapping("/mercadopago")
    public ResponseEntity<Void> receiveMercadoPagoWebHook(
            @RequestBody(required = false) Map<String, Object> payload,
            @RequestHeader(value = "x-signature", required = false) String xSignature,
            @RequestHeader(value = "x-request-id", required = false) String xRequestId,
            @RequestParam(value = "data.id", required = false) String dataId) throws MPException, MPApiException {

        String resolvedDataId = resolveDataId(payload, dataId);
        if (!webhookSignatureValidator.isValid(xSignature, xRequestId, resolvedDataId)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        paymentService.processMercadoPagoWebHook(payload);
        return ResponseEntity.ok().build();
    }

    private String resolveDataId(Map<String, Object> payload, String queryDataId) {
        if (queryDataId != null && !queryDataId.isBlank()) {
            return queryDataId;
        }
        if (payload != null) {
            Object dataValue = payload.get("data");
            if (dataValue instanceof Map<?, ?> data) {
                Object idValue = data.get("id");
                if (idValue != null) {
                    return idValue.toString();
                }
            }
        }
        return null;
    }
}
