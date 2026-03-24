package com.example.task1.config;

import com.example.task1.ticket.model.User;
import com.example.task1.ticket.model.UserRole;
import com.example.task1.ticket.repository.UserRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DataAccessException;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.sql.Connection;

@Component
public class BootstrapUserInitializer implements CommandLineRunner {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    public BootstrapUserInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            JdbcTemplate jdbcTemplate
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        ensureUserIdAutoIncrement();
        ensurePasswordHashColumn();
        createIfMissing(1L, "Alice User", "alice@example.com", "user123", UserRole.USER);
        createIfMissing(2L, "Bob User", "bob@example.com", "user123", UserRole.USER);
        createIfMissing(100L, "Admin One", "admin1@example.com", "admin123", UserRole.ADMIN);
        createIfMissing(101L, "Admin Two", "admin2@example.com", "admin123", UserRole.ADMIN);
        createIfMissing(200L, "Employee One", "employee1@example.com", "employee123", UserRole.EMPLOYEE);
        createIfMissing(201L, "Employee Two", "employee2@example.com", "employee123", UserRole.EMPLOYEE);
    }

    private void createIfMissing(Long id, String name, String email, String password, UserRole role) {
        User user = new User();
        user.setId(id);
        user.setName(name);
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(password));
        user.setRole(role);
        userRepository.upsertBootstrapUser(user);
    }

    private void ensurePasswordHashColumn() {
        jdbcTemplate.execute((Connection connection) -> {
            String databaseProduct = connection.getMetaData().getDatabaseProductName().toLowerCase();

            try {
                jdbcTemplate.execute("ALTER TABLE users ADD COLUMN password_hash VARCHAR(255)");
            } catch (DataAccessException ignored) {
                // Column already exists on fresh databases created from the current schema.
            }

            jdbcTemplate.update("UPDATE users SET password_hash = 'bootstrap-pending' WHERE password_hash IS NULL");

            try {
                if (databaseProduct.contains("mysql")) {
                    jdbcTemplate.execute("ALTER TABLE users MODIFY COLUMN password_hash VARCHAR(255) NOT NULL");
                } else {
                    jdbcTemplate.execute("ALTER TABLE users ALTER COLUMN password_hash SET NOT NULL");
                }
            } catch (DataAccessException ignored) {
                // Column may already be NOT NULL depending on how the database was created.
            }
            return null;
        });
    }

    private void ensureUserIdAutoIncrement() {
        jdbcTemplate.execute((Connection connection) -> {
            String databaseProduct = connection.getMetaData().getDatabaseProductName().toLowerCase();
            if (!databaseProduct.contains("mysql")) {
                return null;
            }

            try {
                jdbcTemplate.execute("ALTER TABLE users MODIFY COLUMN id BIGINT NOT NULL AUTO_INCREMENT");
            } catch (DataAccessException ignored) {
                // Fresh schemas or non-legacy definitions already have the correct id column shape.
            }
            return null;
        });
    }
}
