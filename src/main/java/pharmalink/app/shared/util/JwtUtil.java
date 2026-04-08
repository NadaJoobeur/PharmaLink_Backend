package pharmalink.app.shared.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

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

    // ── Clé secrète ───────────────────────────────────────────
    private SecretKey getSigningKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    // ── Générer un token ──────────────────────────────────────
    public String generateToken(String email, String role) {
        return Jwts.builder()
                .subject(email)
                .claim("role", role)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expiration))
                .signWith(getSigningKey())
                .compact();
    }
    // ── Générer un token TEMPORAIRE (après étape 1 login) ────
    // Dure JWT_TEMP_EXPIRATION (5 min) · claim step=PENDING_TOTP
    public String generateTempToken(String email) {
        return Jwts.builder()
                .subject(email)
                .claim("step", "PENDING_TOTP")   // ← marqueur étape 1
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + tempExpiration))
                .signWith(getSigningKey())
                .compact();
    }

    // ── Vérifier si c'est un token temporaire ────────────────
    public boolean isTempToken(String token) {
        return "PENDING_TOTP".equals(
            extractClaims(token).get("step", String.class)
        );
    }
    // ── Extraire l'email (subject) ────────────────────────────
    public String extractEmail(String token) {
        return extractClaims(token).getSubject();
    }

    // ── Extraire le rôle ──────────────────────────────────────
    public String extractRole(String token) {
        return extractClaims(token).get("role", String.class);
    }

    // ── Valider le token ──────────────────────────────────────
    public boolean isTokenValid(String token, String email) {
        return extractEmail(token).equals(email) && !isTokenExpired(token);
    }

    // ── Vérifier expiration ───────────────────────────────────
    private boolean isTokenExpired(String token) {
        return extractClaims(token).getExpiration().before(new Date());
    }

    // ── Extraire tous les claims ──────────────────────────────
    private Claims extractClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSigningKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
    // ── Générer un token d'activation pour pharmacie ──────────────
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

    // ── Vérifier si c'est un token d'activation pharmacie ──────────────
    public boolean isPharmacyActivationToken(String token) {
        return "PHARMACIEN_ACTIVATION".equals(
                extractClaims(token).get("purpose", String.class)
        );
    }
    // ── Extraire l'ID de la pharmacie depuis le token d'activation ──────────────
    public Long extractPharmacieId(String token) {
        Number value = extractClaims(token).get("pharmacieId", Number.class);
        return value.longValue();
    }

}

