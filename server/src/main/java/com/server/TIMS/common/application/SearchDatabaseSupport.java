package com.server.TIMS.common.application;

import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.SQLException;

@Component
public class SearchDatabaseSupport {
    private final DataSource dataSource;
    private volatile Boolean fullTextSupported;

    public SearchDatabaseSupport(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    public boolean supportsFullText(String query) {
        if (query == null || java.util.Arrays.stream(query.trim().split("\\s+"))
            .mapToLong(term -> term.codePoints().filter(Character::isLetterOrDigit).count())
            .noneMatch(length -> length >= 3)) return false;
        Boolean supported = fullTextSupported;
        if (supported != null) return supported;
        synchronized (this) {
            if (fullTextSupported != null) return fullTextSupported;
            try (var connection = dataSource.getConnection()) {
                String product = connection.getMetaData().getDatabaseProductName().toLowerCase(java.util.Locale.ROOT);
                fullTextSupported = product.contains("mysql") || product.contains("mariadb");
                return fullTextSupported;
            } catch (SQLException error) {
                throw new IllegalStateException("Unable to identify the database search capabilities.", error);
            }
        }
    }
}
