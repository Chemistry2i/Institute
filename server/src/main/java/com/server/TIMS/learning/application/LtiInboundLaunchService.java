package com.server.TIMS.learning.application;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.RSAPublicKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Inbound LTI 1.3 resource-link launch validation (external LMS -> TIMS as tool):
 * verifies the RS256 id_token signature against the platform JWKS, validates
 * issuer/audience/message type, records the launch, and returns its claims.
 */
@Service
public class LtiInboundLaunchService {
    private static final String MESSAGE_TYPE_CLAIM = "https://purl.imsglobal.org/spec/lti/claim/message_type";
    private static final String RESOURCE_LINK_CLAIM = "https://purl.imsglobal.org/spec/lti/claim/resource_link";
    private static final String CONTEXT_CLAIM = "https://purl.imsglobal.org/spec/lti/claim/context";
    private static final String ROLES_CLAIM = "https://purl.imsglobal.org/spec/lti/claim/roles";
    private static final String DEPLOYMENT_CLAIM = "https://purl.imsglobal.org/spec/lti/claim/deployment_id";

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    @Value("${tims.learning.lti.jwks-uri:}")
    private String jwksUri;
    @Value("${tims.learning.lti.platform-issuer:}")
    private String allowedIssuers;
    @Value("${tims.learning.lti.client-id:}")
    private String clientId;

    public LtiInboundLaunchService(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc; this.objectMapper = objectMapper;
    }

    @Transactional
    public Map<String, Object> verifyLaunch(String idToken, String state) {
        if (idToken == null || idToken.isBlank()) throw new AccessDeniedException("Missing LTI id_token");
        if (jwksUri == null || jwksUri.isBlank()) {
            throw new IllegalStateException("LTI platform JWKS URI is not configured (tims.learning.lti.jwks-uri)");
        }
        Claims claims = verifySignature(idToken);
        String issuer = claims.getIssuer();
        if (allowedIssuers != null && !allowedIssuers.isBlank()
                && List.of(allowedIssuers.split(",")).stream().map(String::trim).noneMatch(issuer::equals)) {
            throw new AccessDeniedException("Untrusted LTI issuer");
        }
        if (clientId != null && !clientId.isBlank() && !claims.getAudience().contains(clientId.trim())) {
            throw new AccessDeniedException("LTI launch audience does not match this tool client id");
        }
        Object messageType = claims.get(MESSAGE_TYPE_CLAIM);
        if (!"LtiResourceLinkRequest".equals(messageType)) {
            throw new AccessDeniedException("Unsupported LTI message type");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        UUID launchId = UUID.randomUUID();
        String email = claims.get("email", String.class);
        Object roles = claims.get(ROLES_CLAIM);
        Map<String, Object> context = asMap(claims.get(CONTEXT_CLAIM));
        Map<String, Object> resourceLink = asMap(claims.get(RESOURCE_LINK_CLAIM));
        Object deploymentId = claims.get(DEPLOYMENT_CLAIM);
        try {
            jdbc.update("insert into lti_launches (id, institution_id, issuer, subject, email, roles, context_id,"
                    + " context_title, resource_link_id, deployment_id) values (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                launchId.toString(), null, issuer, claims.getSubject(), email,
                roles == null ? null : roles.toString(),
                context == null ? null : String.valueOf(context.get("id")),
                context == null ? null : String.valueOf(context.get("title")),
                resourceLink == null ? null : String.valueOf(resourceLink.get("id")),
                deploymentId == null ? null : String.valueOf(deploymentId));
        } catch (RuntimeException ignored) {
            // Launch recording is best-effort; signature/claim validation above is authoritative.
        }
        result.put("launchId", launchId.toString());
        result.put("issuer", issuer);
        result.put("subject", claims.getSubject());
        result.put("email", email);
        result.put("name", claims.get("name"));
        result.put("roles", roles);
        result.put("context", context);
        result.put("resourceLink", resourceLink);
        result.put("deploymentId", deploymentId);
        result.put("state", state);
        return result;
    }

    private Claims verifySignature(String idToken) {
        String kid = headerKid(idToken);
        PublicKey publicKey = fetchPlatformKey(kid);
        try {
            return Jwts.parser().verifyWith(publicKey).build().parseSignedClaims(idToken).getPayload();
        } catch (JwtException ex) {
            throw new AccessDeniedException("Invalid LTI launch token: " + ex.getMessage());
        }
    }

    private String headerKid(String idToken) {
        try {
            String header = idToken.split("\\.")[0];
            JsonNode node = objectMapper.readTree(Base64.getUrlDecoder().decode(header));
            JsonNode kid = node.get("kid");
            return kid == null ? null : kid.asText();
        } catch (Exception ex) {
            throw new AccessDeniedException("Malformed LTI launch token");
        }
    }

    private PublicKey fetchPlatformKey(String kid) {
        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(jwksUri.trim()))
                .timeout(Duration.ofSeconds(10)).GET().build();
            String body = httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body();
            JsonNode keys = objectMapper.readTree(body).path("keys");
            for (JsonNode key : keys) {
                String keyKid = key.path("kid").asText(null);
                if (kid != null && !kid.equals(keyKid)) continue;
                if (!"RSA".equals(key.path("kty").asText("RSA"))) continue;
                BigInteger modulus = new BigInteger(1, Base64.getUrlDecoder().decode(key.path("n").asText()));
                BigInteger exponent = new BigInteger(1, Base64.getUrlDecoder().decode(key.path("e").asText()));
                return KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(modulus, exponent));
            }
            throw new AccessDeniedException("No matching platform key found in JWKS");
        } catch (AccessDeniedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalStateException("Could not load LTI platform JWKS", ex);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        return value instanceof Map ? (Map<String, Object>) value : null;
    }
}
