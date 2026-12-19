package com.worldcupticket.ms_notifications.service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class NotificationService {

    private final JavaMailSender mailSender;

    @Value("${app.public-url:http://localhost:8080}")
    private String publicUrl;

    @Value("${ticket.qr.secret:}")
    private String qrSecret;

    public NotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public String buildTicketValidationUrl(String ticketId) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                (qrSecret == null ? "" : qrSecret).getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            String signature = HexFormat.of().formatHex(
                mac.doFinal(ticketId.getBytes(StandardCharsets.UTF_8)));
            String base = publicUrl == null ? "" : publicUrl;
            if (base.endsWith("/")) {
                base = base.substring(0, base.length() - 1);
            }
            return base + "/validate/ticket/" + ticketId + "?sig=" + signature;
        } catch (Exception ex) {
            throw new IllegalStateException("Error generando URL de validación", ex);
        }
    }

    public byte[] generateQr(String payload) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(payload, BarcodeFormat.QR_CODE, 300, 300);
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                MatrixToImageWriter.writeToStream(bitMatrix, "PNG", baos);
                return baos.toByteArray();
            }
        } catch (WriterException | java.io.IOException ex) {
            throw new IllegalStateException("Error generando QR", ex);
        }
    }

    public void sendMail(String destination, String subject, String body, Map<String, byte[]> attachments) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setTo(destination);
            helper.setSubject(subject);
            helper.setText(body, false);
            if (attachments != null) {
                for (Map.Entry<String, byte[]> attachment : attachments.entrySet()) {
                    if (attachment.getValue() != null && attachment.getValue().length > 0) {
                        helper.addAttachment(attachment.getKey(),
                                new ByteArrayResource(attachment.getValue()), "image/png");
                    }
                }
            }
            mailSender.send(message);
            System.out.println("[ms-notifications] Mail sent to " + destination);
        } catch (MessagingException ex) {
            throw new IllegalStateException("Error enviando mail", ex);
        }
    }
}
