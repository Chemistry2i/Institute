package com.server.TIMS.audit.application;

import com.maxmind.geoip2.DatabaseReader;
import com.maxmind.geoip2.exception.AddressNotFoundException;
import com.maxmind.geoip2.exception.GeoIp2Exception;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import jakarta.annotation.PreDestroy;
import java.io.File;
import java.io.IOException;
import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;

@Component
public class AuditLocationResolver {
    private static final Logger logger = LoggerFactory.getLogger(AuditLocationResolver.class);
    private final DatabaseReader database;

    public AuditLocationResolver(@Value("${app.audit.geoip.database-path:}") String databasePath) {
        if (databasePath == null || databasePath.isBlank()) {
            database = null;
            return;
        }
        try {
            database = new DatabaseReader.Builder(new File(databasePath)).build();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not open the configured local GeoIP database", exception);
        }
    }

    public String resolve(String clientIp) {
        if (database == null || !isNumericIpAddress(clientIp)) return null;
        try {
            var city = database.city(InetAddress.getByName(clientIp));
            List<String> parts = new ArrayList<>();
            addIfPresent(parts, city.getCity().getName());
            addIfPresent(parts, city.getMostSpecificSubdivision().getName());
            addIfPresent(parts, city.getCountry().getName());
            return parts.isEmpty() ? null : String.join(", ", parts);
        } catch (AddressNotFoundException exception) {
            return null;
        } catch (IOException | GeoIp2Exception | IllegalArgumentException exception) {
            logger.warn("Could not resolve coarse audit location for the observed client IP", exception);
            return null;
        }
    }

    private boolean isNumericIpAddress(String value) {
        if (value == null || value.isBlank()) return false;
        if (value.indexOf(':') >= 0) return value.matches("[0-9a-fA-F:.]+");
        String[] octets = value.split("\\.", -1);
        if (octets.length != 4) return false;
        for (String octet : octets) {
            if (!octet.matches("\\d{1,3}")) return false;
            int number = Integer.parseInt(octet);
            if (number > 255) return false;
        }
        return true;
    }

    @PreDestroy
    public void close() {
        if (database == null) return;
        try {
            database.close();
        } catch (IOException exception) {
            logger.warn("Could not close the local GeoIP database", exception);
        }
    }

    private void addIfPresent(List<String> parts, String value) {
        if (value != null && !value.isBlank() && !parts.contains(value)) parts.add(value);
    }
}
