package com.worldcupticket.ms_sales.service.impl;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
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
import com.worldcupticket.ms_sales.exception.ResourceNotFoundException;
import com.worldcupticket.ms_sales.exception.ResourceOwnershipException;
import com.worldcupticket.ms_sales.exception.TicketNotAvailableException;
import com.worldcupticket.ms_sales.exception.PdfGenerationException;
import com.worldcupticket.ms_sales.exception.QrGenerationException;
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
            .flatMap(item -> IntStream.rangeClosed(1, item.getQuantity())
                .mapToObj(number -> toTicketResponseDTO(
                    item, catalogByMatchId.get(item.getMatchId()), number)))
            .toList();
    }

    @Override
    public byte[] getTicketQr(String ticketId, Long userId) {
        TicketRef ref = getCompletedTicket(ticketId, userId);
        return generateQr(buildQrPayload(ref));
    }

    @Override
    public byte[] getTicketPdf(String ticketId, Long userId) {
        TicketRef ref = getCompletedTicket(ticketId, userId);
        TicketResponseDTO ticket = toTicketResponseDTO(
            ref.item(), getMatchFromCatalog(ref.item().getMatchId()), ref.number());
        return generatePdf(ref, ticket);
    }

    private TicketRef getCompletedTicket(String ticketId, Long userId) {
        if (ticketId == null || !ticketId.contains("-")) {
            throw new ResourceNotFoundException("Ticket", ticketId);
        }

        String[] parts = ticketId.split("-");
        if (parts.length != 2) {
            throw new ResourceNotFoundException("Ticket", ticketId);
        }

        // Un id que no es "número-número" (ej. "abc-1") es un error del cliente: 404, no 500.
        Long itemId;
        int number;
        try {
            itemId = Long.parseLong(parts[0]);
            number = Integer.parseInt(parts[1]);
        } catch (NumberFormatException ex) {
            throw new ResourceNotFoundException("Ticket", ticketId);
        }

        OrderItem item = orderItemRepository.findById(itemId)
            .orElseThrow(() -> new ResourceNotFoundException("Ticket", ticketId));

        if (!item.getOrder().getUserId().equals(userId)) {
            throw new ResourceOwnershipException("Ticket", ticketId);
        }
        if (item.getOrder().getStatus() != Status.COMPLETED) {
            throw new TicketNotAvailableException(ticketId);
        }
        if (number < 1 || number > item.getQuantity()) {
            throw new ResourceNotFoundException("Ticket", ticketId);
        }

        return new TicketRef(item, number);
    }

    private TicketResponseDTO toTicketResponseDTO(OrderItem item, MatchCatalogDTO match, int ticketNumber) {
        String sectorName = match.stadium().sectors().stream()
            .filter(sector -> sector.id().equals(item.getSectorId()))
            .findFirst()
            .map(StadiumSectorCatalogDTO::name)
            .orElse(item.getSectorId());

        String ticketId = item.getId() + "-" + ticketNumber;

        return new TicketResponseDTO(
            ticketId,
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
            ticketNumber,
            1,
            "/api/sales/tickets/" + ticketId + "/qr"
        );
    }

    private byte[] generatePdf(TicketRef ref, TicketResponseDTO ticket) {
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
            addPdfField(document, "Entrada", ticket.ticketId(), labelFont, valueFont);
            addPdfField(document, "N.º de entrada", ticket.ticketNumber().toString(), labelFont, valueFont);
            addPdfField(document, "Partido", ticket.localTeam() + " vs " + ticket.awayTeam(), labelFont, valueFont);
            addPdfField(document, "Sede", ticket.stadiumName() + " - " + ticket.city(), labelFont, valueFont);
            addPdfField(document, "Fecha",
                    ticket.date().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")), labelFont, valueFont);
            addPdfField(document, "Sector", ticket.sectorName(), labelFont, valueFont);

            document.add(new Paragraph(" "));
            Image qr = Image.getInstance(generateQr(buildQrPayload(ref)));
            qr.scaleToFit(180, 180);
            qr.setAlignment(Element.ALIGN_CENTER);
            document.add(qr);
        } catch (Exception ex) {
            throw new PdfGenerationException(ex);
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

    private String buildQrPayload(TicketRef ref) {
        OrderItem item = ref.item();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", item.getOrder().getId());
        payload.put("ticketId", item.getId() + "-" + ref.number());
        payload.put("ticketNumber", ref.number());
        payload.put("matchId", item.getMatchId());
        payload.put("sectorId", item.getSectorId());
        payload.put("quantity", 1);

        try {
            return objectMapper.writeValueAsString(payload);
        } catch (IOException e) {
            throw new QrGenerationException(e);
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
            throw new QrGenerationException(e);
        }
    }

    private MatchCatalogDTO getMatchFromCatalog(String matchId) {
        String url = "http://ms-catalog/api/catalog/matches/" + matchId;
        try {
            return restTemplate.getForObject(url, MatchCatalogDTO.class);
        } catch (HttpClientErrorException.NotFound e) {
            throw new ResourceNotFoundException("Match", matchId);
        }
    }

    private record TicketRef(OrderItem item, int number) {
    }

}
