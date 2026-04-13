package pharmalink.app.shared.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import pharmalink.app.modules.assistant.model.PermissionAssistant;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class JwtUtil {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expiration;

    @Value("${jwt.temp-expiration}")
    private long tempExpiration;

    @Value("${jwt.activation-expiration}")
    private long activationExpiration;

    @Value("${jwt.remember-expiration}")
    private long rememberExpiration;
    
    // ── Clé secrète ───────────────────────────────────────────
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // Génère un token simple sans permissions ni option remember-me.
// Cette méthode garde la compatibilité avec les anciens appels.
public String generateToken(String email, String role) {
    return generateToken(email, role, null, false);
}

// Génère un token standard avec ou sans remember-me.
// Elle est utilisée pour les utilisateurs qui n'ont pas de permissions spécifiques à embarquer.
public String generateToken(String email, String role, boolean rememberMe) {
    return generateToken(email, role, null, rememberMe);
}

// Génère un token complet avec rôle, permissions éventuelles et durée adaptée.
// Pour un assistant, les permissions sont ajoutées afin que le frontend puisse les lire depuis le JWT.
public String generateToken(String email,
                            String role,
                            Set<PermissionAssistant> permissions,
                            boolean rememberMe) {
    long tokenExpiration = rememberMe ? rememberExpiration : expiration;

    Date issuedAt = new Date();
    Date expiresAt = new Date(System.currentTimeMillis() + tokenExpiration);

    if (permissions != null && !permissions.isEmpty()) {
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .claim("permissions", permissions.stream()
                        .filter(Objects::nonNull)
                        .map(Enum::name)
                        .sorted()
                        .toList())
                .issuedAt(issuedAt)
                .expiration(expiresAt)
                .signWith(getSigningKey())
                .compact();
    }

    return Jwts.builder()
            .subject(email)
            .claim("role", role)
            .issuedAt(issuedAt)
            .expiration(expiresAt)
            .signWith(getSigningKey())
            .compact();
}


    public String generateTempToken(String email) {
        return Jwts.builder()
                .subject(email)
                .claim("step", "PENDING_TOTP")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + tempExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    public boolean isTempToken(String token) {
        return "PENDING_TOTP".equals(
                extractClaims(token).get("step", String.class)
        );
    }

    public String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

    public String extractRole(String token) {
        return extractClaims(token).get("role", String.class);
    }

    public boolean isTokenValid(String token, String email) {
        return extractEmail(token).equals(email) && !isTokenExpired(token);
    }

    private boolean isTokenExpired(String token) {
        return extractClaims(token).getExpiration().before(new Date());
    }

    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public String generatePharmacyActivationToken(Long pharmacieId, String email) {
        return Jwts.builder()
                .subject(email)
                .claim("purpose", "PHARMACIEN_ACTIVATION")
                .claim("pharmacieId", pharmacieId)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + activationExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    public boolean isPharmacyActivationToken(String token) {
        return "PHARMACIEN_ACTIVATION".equals(
                extractClaims(token).get("purpose", String.class)
        );
    }

    public Long extractPharmacieId(String token) {
        Number value = extractClaims(token).get("pharmacieId", Number.class);
        return value.longValue();
    }

    public String generateAssistantActivationToken(
            String email,
            Long pharmacieId,
            String nom,
            String prenom,
            String telephone,
            Set<PermissionAssistant> permissions
    ) {
        return Jwts.builder()
                .subject(email)
                .claim("purpose", "ASSISTANT_ACTIVATION")
                .claim("pharmacieId", pharmacieId)
                .claim("assistantNom", nom)
                .claim("assistantPrenom", prenom)
                .claim("assistantTelephone", telephone)
                .claim("assistantPermissions", serializePermissions(permissions))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + activationExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    public boolean isAssistantActivationToken(String token) {
        return "ASSISTANT_ACTIVATION".equals(
                extractClaims(token).get("purpose", String.class)
        );
    }

    public String extractAssistantNom(String token) {
        return extractClaims(token).get("assistantNom", String.class);
    }

    public String extractAssistantPrenom(String token) {
        return extractClaims(token).get("assistantPrenom", String.class);
    }

    public String extractAssistantTelephone(String token) {
        return extractClaims(token).get("assistantTelephone", String.class);
    }

    public Set<PermissionAssistant> extractAssistantPermissions(String token) {
        String value = extractClaims(token).get("assistantPermissions", String.class);

        if (value == null || value.isBlank()) {
            return EnumSet.noneOf(PermissionAssistant.class);
        }

        return Arrays.stream(value.split(","))
                .map(String::trim)
                .filter(part -> !part.isEmpty())
                .map(PermissionAssistant::valueOf)
                .collect(Collectors.toCollection(() -> EnumSet.noneOf(PermissionAssistant.class)));
    }

    private String serializePermissions(Set<PermissionAssistant> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return "";
        }

        return permissions.stream()
                .filter(Objects::nonNull)
                .map(Enum::name)
                .sorted()
                .collect(Collectors.joining(","));
    }
}
