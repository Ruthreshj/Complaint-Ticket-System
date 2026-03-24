package com.example.task1.ticket.repository;

import com.example.task1.ticket.model.User;
import com.example.task1.ticket.model.UserRole;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.Optional;

@Repository
public class UserRepository {
    private static final RowMapper<User> USER_ROW_MAPPER = (rs, rowNum) -> {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setName(rs.getString("name"));
        user.setEmail(rs.getString("email"));
        user.setPasswordHash(rs.getString("password_hash"));
        user.setRole(UserRole.valueOf(rs.getString("role")));
        return user;
    };

    private final JdbcTemplate jdbcTemplate;

    public UserRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<User> findById(Long id) {
        return jdbcTemplate.query(
                        "SELECT id, name, email, password_hash, role FROM users WHERE id = ?",
                        USER_ROW_MAPPER,
                        id
                ).stream()
                .findFirst();
    }

    public Optional<User> findByEmail(String email) {
        return jdbcTemplate.query(
                        "SELECT id, name, email, password_hash, role FROM users WHERE email = ?",
                        USER_ROW_MAPPER,
                        email
                ).stream()
                .findFirst();
    }

    public boolean existsByEmail(String email) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE email = ?",
                Integer.class,
                email
        );
        return count != null && count > 0;
    }

    public User create(User user) {
        if (user.getId() == null) {
            Long nextId = jdbcTemplate.queryForObject(
                    "SELECT COALESCE(MAX(id), 0) + 1 FROM users",
                    Long.class
            );
            user.setId(nextId);
            jdbcTemplate.update(
                    "INSERT INTO users (id, name, email, password_hash, role) VALUES (?, ?, ?, ?, ?)",
                    user.getId(),
                    user.getName(),
                    user.getEmail(),
                    user.getPasswordHash(),
                    user.getRole().name()
            );
            return user;
        }

        jdbcTemplate.update(
                "INSERT INTO users (id, name, email, password_hash, role) VALUES (?, ?, ?, ?, ?)",
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getRole().name()
        );
        return user;
    }

    public void upsertBootstrapUser(User user) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ?",
                Integer.class,
                user.getId()
        );

        if (count != null && count > 0) {
            jdbcTemplate.update(
                    "UPDATE users SET name = ?, email = ?, password_hash = ?, role = ? WHERE id = ?",
                    user.getName(),
                    user.getEmail(),
                    user.getPasswordHash(),
                    user.getRole().name(),
                    user.getId()
            );
            return;
        }

        jdbcTemplate.update(
                "INSERT INTO users (id, name, email, password_hash, role) VALUES (?, ?, ?, ?, ?)",
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPasswordHash(),
                user.getRole().name()
        );
    }
}
