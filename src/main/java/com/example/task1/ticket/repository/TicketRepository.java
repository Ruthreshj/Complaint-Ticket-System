package com.example.task1.ticket.repository;

import com.example.task1.ticket.model.Ticket;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;
import java.util.Optional;

@Repository
public class TicketRepository {
    private static final RowMapper<Ticket> TICKET_ROW_MAPPER = (rs, rowNum) -> {
        Ticket ticket = new Ticket();
        ticket.setId(rs.getLong("id"));
        ticket.setTitle(rs.getString("title"));
        ticket.setDescription(rs.getString("description"));
        ticket.setStatus(rs.getString("status"));
        ticket.setResolutionNote(rs.getString("resolution_note"));
        ticket.setCreatedBy(rs.getLong("created_by"));
        long assignedTo = rs.getLong("assigned_to");
        ticket.setAssignedTo(rs.wasNull() ? null : assignedTo);
        ticket.setCreatedAt(rs.getTimestamp("created_at").toLocalDateTime());
        ticket.setUpdatedAt(rs.getTimestamp("updated_at").toLocalDateTime());
        return ticket;
    };

    private final JdbcTemplate jdbcTemplate;

    public TicketRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Ticket save(Ticket ticket) {
        if (ticket.getId() == null) {
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(
                        "INSERT INTO tickets (title, description, status, resolution_note, created_by, assigned_to, created_at, updated_at) " +
                                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                        Statement.RETURN_GENERATED_KEYS
                );
                ps.setString(1, ticket.getTitle());
                ps.setString(2, ticket.getDescription());
                ps.setString(3, ticket.getStatus());
                ps.setString(4, ticket.getResolutionNote());
                ps.setLong(5, ticket.getCreatedBy());
                if (ticket.getAssignedTo() == null) {
                    ps.setNull(6, java.sql.Types.BIGINT);
                } else {
                    ps.setLong(6, ticket.getAssignedTo());
                }
                ps.setObject(7, ticket.getCreatedAt());
                ps.setObject(8, ticket.getUpdatedAt());
                return ps;
            }, keyHolder);

            Number key = keyHolder.getKey();
            if (key != null) {
                ticket.setId(key.longValue());
            }
            return ticket;
        }

        jdbcTemplate.update(
                "UPDATE tickets SET title = ?, description = ?, status = ?, resolution_note = ?, created_by = ?, assigned_to = ?, created_at = ?, updated_at = ? WHERE id = ?",
                ticket.getTitle(),
                ticket.getDescription(),
                ticket.getStatus(),
                ticket.getResolutionNote(),
                ticket.getCreatedBy(),
                ticket.getAssignedTo(),
                ticket.getCreatedAt(),
                ticket.getUpdatedAt(),
                ticket.getId()
        );
        return ticket;
    }

    public Optional<Ticket> findById(Long id) {
        return jdbcTemplate.query(
                        "SELECT id, title, description, status, resolution_note, created_by, assigned_to, created_at, updated_at FROM tickets WHERE id = ?",
                        TICKET_ROW_MAPPER,
                        id
                ).stream()
                .findFirst();
    }

    public List<Ticket> findAll() {
        return jdbcTemplate.query(
                "SELECT id, title, description, status, resolution_note, created_by, assigned_to, created_at, updated_at FROM tickets ORDER BY id",
                TICKET_ROW_MAPPER
        );
    }

    public List<Ticket> findByCreatedBy(Long createdBy) {
        return jdbcTemplate.query(
                "SELECT id, title, description, status, resolution_note, created_by, assigned_to, created_at, updated_at FROM tickets WHERE created_by = ? ORDER BY id",
                TICKET_ROW_MAPPER,
                createdBy
        );
    }

    public List<Ticket> findByAssignedTo(Long assignedTo) {
        return jdbcTemplate.query(
                "SELECT id, title, description, status, resolution_note, created_by, assigned_to, created_at, updated_at FROM tickets WHERE assigned_to = ? ORDER BY id",
                TICKET_ROW_MAPPER,
                assignedTo
        );
    }
}
