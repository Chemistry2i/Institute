package com.server.TIMS.documents.application;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

@Component
public class AntivirusScanner {
    private final boolean enabled;
    private final String host;
    private final int port;
    private final int timeoutMillis;

    public AntivirusScanner(
        @Value("${app.documents.antivirus.enabled:false}") boolean enabled,
        @Value("${app.documents.antivirus.clamav.host:localhost}") String host,
        @Value("${app.documents.antivirus.clamav.port:3310}") int port,
        @Value("${app.documents.antivirus.timeout-ms:10000}") int timeoutMillis
    ) {
        this.enabled = enabled;
        this.host = host;
        this.port = port;
        this.timeoutMillis = timeoutMillis;
    }

    public void scan(byte[] content) {
        if (!enabled) return;
        if (content == null) throw new IllegalArgumentException("The uploaded file could not be scanned");
        try (Socket socket = new Socket()) {
            socket.connect(new InetSocketAddress(host, port), timeoutMillis);
            socket.setSoTimeout(timeoutMillis);
            DataOutputStream output = new DataOutputStream(socket.getOutputStream());
            output.write("zINSTREAM\0".getBytes(StandardCharsets.US_ASCII));
            for (int offset = 0; offset < content.length; offset += 8192) {
                int size = Math.min(8192, content.length - offset);
                output.writeInt(size);
                output.write(content, offset, size);
            }
            output.writeInt(0);
            output.flush();
            ByteArrayOutputStream response = new ByteArrayOutputStream();
            int value;
            while ((value = socket.getInputStream().read()) != -1) {
                if (value == 0 || value == '\n') break;
                response.write(value);
            }
            String result = response.toString(StandardCharsets.US_ASCII).trim();
            if (result.endsWith(" OK")) return;
            if (result.contains(" FOUND")) {
                throw new IllegalArgumentException("The uploaded file was rejected by antivirus scanning");
            }
            throw new IllegalStateException("Antivirus scanning returned an invalid response");
        } catch (IllegalArgumentException exception) {
            throw exception;
        } catch (IOException exception) {
            throw new IllegalStateException("Antivirus scanning is unavailable; the upload was not accepted", exception);
        }
    }

    public boolean isEnabled() {
        return enabled;
    }
}
