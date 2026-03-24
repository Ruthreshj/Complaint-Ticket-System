package com.example.task1.ticket.controller;

import com.example.task1.ticket.dto.AssignTicketRequest;
import com.example.task1.ticket.dto.CreateTicketRequest;
import com.example.task1.ticket.dto.TicketResponse;
import com.example.task1.ticket.dto.UpdateStatusRequest;
import com.example.task1.auth.security.AppUserPrincipal;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import com.example.task1.ticket.service.TicketService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/tickets")
@SecurityRequirement(name = "bearerAuth")
public class TicketController {
    private final TicketService ticketService;

    public TicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse raiseTicket(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @Valid @RequestBody CreateTicketRequest request
    ) {
        return TicketResponse.from(ticketService.createTicket(principal.id(), request));
    }

    @GetMapping
    public List<TicketResponse> getAllTickets(@AuthenticationPrincipal AppUserPrincipal principal) {
        return ticketService.getAllTickets(principal.id()).stream()
                .map(TicketResponse::from)
                .toList();
    }

    @GetMapping("/{id}")
    public TicketResponse getTicketById(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUserPrincipal principal
    ) {
        return TicketResponse.from(ticketService.getById(id, principal.id()));
    }

    @PutMapping("/{id}/assign")
    public TicketResponse assignTicket(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUserPrincipal principal,
            @Valid @RequestBody AssignTicketRequest request
    ) {
        return TicketResponse.from(ticketService.assignTicket(id, principal.id(), request));
    }

    @PutMapping("/{id}/status")
    public TicketResponse updateTicketStatus(
            @PathVariable Long id,
            @AuthenticationPrincipal AppUserPrincipal principal,
            @Valid @RequestBody UpdateStatusRequest request
    ) {
        return TicketResponse.from(ticketService.updateStatus(id, principal.id(), request));
    }
}
