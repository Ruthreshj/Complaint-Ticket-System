package com.example.task1.ticket.service;

import com.example.task1.ticket.dto.AssignTicketRequest;
import com.example.task1.ticket.dto.CreateTicketRequest;
import com.example.task1.ticket.dto.UpdateStatusRequest;
import com.example.task1.ticket.exception.ApiException;
import com.example.task1.ticket.model.Ticket;
import com.example.task1.ticket.model.User;
import com.example.task1.ticket.model.UserRole;
import com.example.task1.ticket.repository.TicketRepository;
import com.example.task1.ticket.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class TicketService {
    private final TicketRepository ticketRepository;
    private final UserRepository userRepository;

    public TicketService(TicketRepository ticketRepository, UserRepository userRepository) {
        this.ticketRepository = ticketRepository;
        this.userRepository = userRepository;
    }

    public Ticket createTicket(Long creatorId, CreateTicketRequest request) {
        User creator = requireUser(creatorId);
        if (creator.getRole() != UserRole.USER) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only USER can raise ticket");
        }
        LocalDateTime now = LocalDateTime.now();
        Ticket ticket = new Ticket();
        ticket.setTitle(request.title());
        ticket.setDescription(request.description());
        ticket.setCreatedBy(creatorId);
        ticket.setStatus("OPEN");
        ticket.setCreatedAt(now);
        ticket.setUpdatedAt(now);
        return ticketRepository.save(ticket);
    }

    public List<Ticket> getAllTickets(Long requesterId) {
        User requester = requireUser(requesterId);
        if (requester.getRole() == UserRole.ADMIN) {
            return ticketRepository.findAll();
        }
        if (requester.getRole() == UserRole.EMPLOYEE) {
            return ticketRepository.findByAssignedTo(requesterId);
        }
        return ticketRepository.findByCreatedBy(requesterId);
    }

    public Ticket getById(Long id, Long requesterId) {
        User requester = requireUser(requesterId);
        Ticket ticket = getTicket(id);
        if (requester.getRole() == UserRole.ADMIN) {
            return ticket;
        }
        if (requester.getRole() == UserRole.EMPLOYEE && requesterId.equals(ticket.getAssignedTo())) {
            return ticket;
        }
        if (requester.getRole() == UserRole.USER && ticket.getCreatedBy().equals(requesterId)) {
            return ticket;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "Access denied");
    }

    public Ticket assignTicket(Long ticketId, Long adminId, AssignTicketRequest request) {
        User admin = requireUser(adminId);
        if (admin.getRole() != UserRole.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only ADMIN can assign tickets");
        }
        User assignee = requireUser(request.assignedTo());
        if (assignee.getRole() != UserRole.EMPLOYEE) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "assignedTo must reference EMPLOYEE");
        }
        Ticket ticket = getTicket(ticketId);
        ticket.setAssignedTo(request.assignedTo());
        ticket.setStatus("ASSIGNED");
        ticket.setUpdatedAt(LocalDateTime.now());
        return ticketRepository.save(ticket);
    }

    public Ticket updateStatus(Long ticketId, Long actorId, UpdateStatusRequest request) {
        ensureAdminOrAssignedEmployee(actorId, ticketId);
        Ticket ticket = getTicket(ticketId);
        if (request.resolutionNote() != null && !request.resolutionNote().isBlank()) {
            ticket.setResolutionNote(request.resolutionNote());
        }
        ticket.setStatus(request.status());
        ticket.setUpdatedAt(LocalDateTime.now());
        return ticketRepository.save(ticket);
    }

    private Ticket getTicket(Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Ticket not found for id " + id));
    }

    private User requireUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "User not found for id " + id));
    }

    private void ensureAdminOrAssignedEmployee(Long actorId, Long ticketId) {
        User actor = requireUser(actorId);
        if (actor.getRole() == UserRole.ADMIN) {
            return;
        }

        Ticket ticket = getTicket(ticketId);
        if (actor.getRole() == UserRole.EMPLOYEE && actorId.equals(ticket.getAssignedTo())) {
            return;
        }

        throw new ApiException(HttpStatus.FORBIDDEN, "Access denied");
    }
}
