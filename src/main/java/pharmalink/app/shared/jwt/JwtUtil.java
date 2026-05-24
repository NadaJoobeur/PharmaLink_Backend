package pharmalink.app.shared.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import pharmalink.app.domain.comptes.model.PermissionAssistant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Date;
import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Component
// Centralise la generation, la lecture et la validation des JWT applicatifs.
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
    
    // â”€â”€ ClÃ© secrÃ¨te â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // GÃ©nÃ¨re un token simple sans permissions ni option remember-me.
// Cette mÃ©thode garde la compatibilitÃ© avec les anciens appels.
public String generateToken(String email, String role) {
    return generateToken(email, role, null, false);
}

// GÃ©nÃ¨re un token standard avec ou sans remember-me.
// Elle est utilisÃ©e pour les utilisateurs qui n'ont pas de permissions spÃ©cifiques Ã  embarquer.
public String generateToken(String email, String role, boolean rememberMe) {
    return generateToken(email, role, null, rememberMe);
}

// GÃ©nÃ¨re un token complet avec rÃ´le, permissions Ã©ventuelles et durÃ©e adaptÃ©e.
// Pour un assistant, les permissions sont ajoutÃ©es afin que le frontend puisse les lire depuis le JWT.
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


// Genere un token temporaire reserve a la seconde etape du login admin.
    public String generateTempToken(String email) {
        return Jwts.builder()
                .subject(email)
                .claim("step", "PENDING_TOTP")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + tempExpiration))
                .signWith(getSigningKey())
                .compact();
    }

// Indique si le token correspond a un tempToken admin.
    public boolean isTempToken(String token) {
        return "PENDING_TOTP".equals(
                extractClaims(token).get("step", String.class)
        );
    }

// Extrait l'email contenu dans le payload du token.
    public String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

// Extrait la date d emission du token.
    public Date extractIssuedAt(String token) {
        return extractClaims(token).getIssuedAt();
    }

// Extrait le role contenu dans le payload du token.
    public String extractRole(String token) {
        return extractClaims(token).get("role", String.class);
    }

// Verifie que le token appartient a l'email attendu et n'est pas expire.
    public boolean isTokenValid(String token, String email) {
        return extractEmail(token).equals(email) && !isTokenExpired(token);
    }

// Indique si la date d'expiration du token est deja depassee.
    private boolean isTokenExpired(String token) {
        return extractClaims(token).getExpiration().before(new Date());
    }

// Parse le token signe pour en extraire le payload complet.
    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

// Genere le token d'activation du pharmacien proprietaire d'une pharmacie.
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

// Verifie si le token correspond a une activation de pharmacie.
    public boolean isPharmacyActivationToken(String token) {
        return "PHARMACIEN_ACTIVATION".equals(
                extractClaims(token).get("purpose", String.class)
        );
    }

// Extrait l'identifiant pharmacie embarque dans le token.
    public Long extractPharmacieId(String token) {
        Number value = extractClaims(token).get("pharmacieId", Number.class);
        return value.longValue();
    }

// Genere le token d'activation d'un assistant avec ses donnees utiles.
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

// Verifie si le token correspond a une activation d'assistant.
    public boolean isAssistantActivationToken(String token) {
        return "ASSISTANT_ACTIVATION".equals(
                extractClaims(token).get("purpose", String.class)
        );
    }

// Extrait le nom de l'assistant depuis le token d'activation.
    public String extractAssistantNom(String token) {
        return extractClaims(token).get("assistantNom", String.class);
    }

// Extrait le prenom de l'assistant depuis le token d'activation.
    public String extractAssistantPrenom(String token) {
        return extractClaims(token).get("assistantPrenom", String.class);
    }

// Extrait le telephone de l'assistant depuis le token d'activation.
    public String extractAssistantTelephone(String token) {
        return extractClaims(token).get("assistantTelephone", String.class);
    }

// Extrait les permissions assistant contenues dans le token d'activation.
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

// Serialize les permissions assistant pour les embarquer dans un token.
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
