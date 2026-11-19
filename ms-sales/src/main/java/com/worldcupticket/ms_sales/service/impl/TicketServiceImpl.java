package com.worldcupticket.ms_sales.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import com.worldcupticket.ms_sales.domain.Order;
import com.worldcupticket.ms_sales.domain.OrderItem;
import com.worldcupticket.ms_sales.dto.MatchCatalogDTO;
import com.worldcupticket.ms_sales.dto.StadiumSectorCatalogDTO;
import com.worldcupticket.ms_sales.dto.TicketResponseDTO;
import com.worldcupticket.ms_sales.enums.Status;
import com.worldcupticket.ms_sales.repository.OrderItemRepository;
import com.worldcupticket.ms_sales.repository.OrderRepository;
import com.worldcupticket.ms_sales.service.TicketService;

import lombok.AllArgsConstructor;

@Service
@AllArgsConstructor
public class TicketServiceImpl implements TicketService {

    private static final int QR_SIZE = 300;

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public List<TicketResponseDTO> getMyTickets(Long userId) {
        List<Order> completedOrders = orderRepository.findByUserIdAndStatus(userId, Status.COMPLETED);

        List<OrderItem> items = completedOrders.stream()
            .flatMap(order -> order.getItems().stream())
            .toList();

        Map<String, MatchCatalogDTO> catalogByMatchId = items.stream()
            .map(OrderItem::getMatchId)
            .distinct()
            .collect(Collectors.toMap(Function.identity(), this::getMatchFromCatalog));

        return items.stream()
            .map(item -> toTicketResponseDTO(item, catalogByMatchId.get(item.getMatchId())))
            .toList();
    }

    @Override
    public byte[] getTicketQr(Long ticketId, Long userId) {
        OrderItem item = getCompletedTicket(ticketId, userId);
        return generateQr(buildQrPayload(item));
    }

    @Override
    public byte[] getTicketPdf(Long ticketId, Long userId) {
        OrderItem item = getCompletedTicket(ticketId, userId);
        TicketResponseDTO ticket = toTicketResponseDTO(item, getMatchFromCatalog(item.getMatchId()));
        return generatePdf(item, ticket);
    }

    private OrderItem getCompletedTicket(Long ticketId, Long userId) {
        OrderItem item = orderItemRepository.findById(ticketId)
            .orElseThrow(() -> new RuntimeException("Ticket not found"));

        if (!item.getOrder().getUserId().equals(userId)) {
            throw new RuntimeException("This ticket does not belong to you");
        }
        if (item.getOrder().getStatus() != Status.COMPLETED) {
            throw new RuntimeException("Ticket is not available yet");
        }

        return item;
    }

    private TicketResponseDTO toTicketResponseDTO(OrderItem item, MatchCatalogDTO match) {
        String sectorName = match.stadium().sectors().stream()
            .filter(sector -> sector.id().equals(item.getSectorId()))
            .findFirst()
            .map(StadiumSectorCatalogDTO::name)
            .orElse(item.getSectorId());

        return new TicketResponseDTO(
            item.getId(),
            item.getOrder().getId(),
            item.getMatchId(),
            match.localTeam().country(),
            match.awayTeam().country(),
            match.stadium().name(),
            match.stadium().city(),
            match.date(),
            match.stage(),
            item.getSectorId(),
            sectorName,
            item.getQuantity(),
            "/api/sales/tickets/" + item.getId() + "/qr"
        );
    }

    private byte[] generatePdf(OrderItem item, TicketResponseDTO ticket) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 48, 48, 48, 48);

        try {
            PdfWriter.getInstance(document, out);
            document.open();

            Font titleFont = new Font(Font.HELVETICA, 22, Font.BOLD);
            Font subtitleFont = new Font(Font.HELVETICA, 12, Font.NORMAL);
            Font labelFont = new Font(Font.HELVETICA, 11, Font.BOLD);
            Font valueFont = new Font(Font.HELVETICA, 11, Font.NORMAL);

            document.add(new Paragraph("WorldCupTicket", titleFont));
            document.add(new Paragraph("Entrada oficial - " + ticket.stage(), subtitleFont));
            document.add(new Paragraph(" "));

            addPdfField(document, "Orden", ticket.orderId().toString(), labelFont, valueFont);
            addPdfField(document, "Entrada", ticket.ticketId().toString(), labelFont, valueFont);
            addPdfField(document, "Partido", ticket.localTeam() + " vs " + ticket.awayTeam(), labelFont, valueFont);
            addPdfField(document, "Sede", ticket.stadiumName() + " - " + ticket.city(), labelFont, valueFont);
            addPdfField(document, "Fecha",
                    ticket.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), labelFont, valueFont);
            addPdfField(document, "Sector", ticket.sectorName(), labelFont, valueFont);
            addPdfField(document, "Cantidad", ticket.quantity().toString(), labelFont, valueFont);

            document.add(new Paragraph(" "));
            Image qr = Image.getInstance(generateQr(buildQrPayload(item)));
            qr.scaleToFit(180, 180);
            qr.setAlignment(Element.ALIGN_CENTER);
            document.add(qr);
        } catch (Exception ex) {
            throw new IllegalStateException("Error generando PDF de la entrada", ex);
        } finally {
            document.close();
        }

        return out.toByteArray();
    }

    private void addPdfField(Document document, String label, String value, Font labelFont, Font valueFont)
            throws DocumentException {
        Paragraph paragraph = new Paragraph();
        paragraph.add(new Chunk(label + ": ", labelFont));
        paragraph.add(new Chunk(value, valueFont));
        document.add(paragraph);
    }

    private String buildQrPayload(OrderItem item) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", item.getOrder().getId());
        payload.put("ticketId", item.getId());
        payload.put("matchId", item.getMatchId());
        payload.put("sectorId", item.getSectorId());
        payload.put("quantity", item.getQuantity());

        try {
            return objectMapper.writeValueAsString(payload);
        } catch (IOException e) {
            throw new IllegalStateException("Error building QR payload", e);
        }
    }

    private byte[] generateQr(String payload) {
        try {
            QRCodeWriter writer = new QRCodeWriter();
            BitMatrix bitMatrix = writer.encode(payload, BarcodeFormat.QR_CODE, QR_SIZE, QR_SIZE);
            try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
                MatrixToImageWriter.writeToStream(bitMatrix, "PNG", baos);
                return baos.toByteArray();
            }
        } catch (WriterException | IOException e) {
            throw new IllegalStateException("Error generando QR", e);
        }
    }

    private MatchCatalogDTO getMatchFromCatalog(String matchId) {
        String url = "http://ms-catalog/api/catalog/matches/" + matchId;
        return restTemplate.getForObject(url, MatchCatalogDTO.class);
    }

}
