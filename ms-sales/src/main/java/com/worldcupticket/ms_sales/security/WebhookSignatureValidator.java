package com.worldcupticket.ms_sales.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Locale;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class WebhookSignatureValidator {

    @Value("${mercadopago.webhook-secret:}")
    private String secret;

    public boolean isValid(String xSignature, String xRequestId, String dataId) {
        if (secret == null || secret.isBlank() || xSignature == null || xSignature.isBlank()
                || dataId == null || dataId.isBlank()) {
            return false;
        }

        String ts = null;
        String v1 = null;
        for (String part : xSignature.split(",")) {
            String[] pair = part.trim().split("=", 2);
            if (pair.length != 2) {
                continue;
            }
            if ("ts".equals(pair[0])) {
                ts = pair[1];
            } else if ("v1".equals(pair[0])) {
                v1 = pair[1];
            }
        }

        if (ts == null || v1 == null) {
            return false;
        }

        String manifest = buildManifest(dataId, xRequestId, ts);

        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.trim().getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal(manifest.getBytes(StandardCharsets.UTF_8));
            byte[] received = HexFormat.of().parseHex(v1);
            return MessageDigest.isEqual(expected, received);
        } catch (Exception ex) {
            return false;
        }
    }

    private String buildManifest(String dataId, String requestId, String ts) {
        StringBuilder manifest = new StringBuilder();
        manifest.append("id:").append(dataId.toLowerCase(Locale.ROOT)).append(';');
        if (requestId != null && !requestId.isBlank()) {
            manifest.append("request-id:").append(requestId).append(';');
        }
        manifest.append("ts:").append(ts).append(';');
        return manifest.toString();
    }
}
