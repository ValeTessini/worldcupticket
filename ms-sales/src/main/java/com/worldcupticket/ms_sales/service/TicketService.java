package com.worldcupticket.ms_sales.service;

import java.util.List;

import com.worldcupticket.ms_sales.dto.TicketResponseDTO;
import com.worldcupticket.ms_sales.dto.TicketValidationDTO;

public interface TicketService {

    List<TicketResponseDTO> getMyTickets(Long userId);
    byte[] getTicketQr(String ticketId, Long userId);
    byte[] getTicketPdf(String ticketId, Long userId);
    TicketValidationDTO validateTicket(String ticketId, String signature);

}
