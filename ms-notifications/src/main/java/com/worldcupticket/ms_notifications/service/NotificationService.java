package com.worldcupticket.ms_notifications.service;

import java.io.ByteArrayOutputStream;
import java.util.Map;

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

    public NotificationService(JavaMailSender mailSender) {
        this.mailSender = mailSender;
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
