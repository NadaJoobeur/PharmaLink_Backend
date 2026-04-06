package pharmalink.app.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import pharmalink.app.shared.util.JwtUtil;

import java.io.IOException;
import java.util.List;

@Component
@RequiredArgsConstructor
public class JwtFilter extends OncePerRequestFilter {

    private final JwtUtil jwtUtil;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        // 1. Lire le header Authorization
        String authHeader = request.getHeader("Authorization");

        // 2. Si pas de token → on laisse passer sans authentifier
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // 3. Extraire le token (enlever "Bearer ")
        String token = authHeader.substring(7);

        try {
            // 4. Extraire email et role depuis le token
            String email = jwtUtil.extractEmail(token);
            String role  = jwtUtil.extractRole(token);

            // 5. Si utilisateur pas encore authentifié dans ce contexte
            if (email != null &&
                SecurityContextHolder.getContext().getAuthentication() == null) {
                // Après extraction du token, avant d'injecter dans le contexte
                // 6. Valider le token
                if (jwtUtil.isTokenValid(token, email)) {
                     // Bloquer les tempTokens sur les routes autres que verify-totp
                    if (jwtUtil.isTempToken(token) &&
                        !request.getRequestURI().equals("/api/admin/verify-totp")) {
                        filterChain.doFilter(request, response);
                        return;
                    }
                    // 7. Construire l'authentification Spring Security
                    UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                            email,
                            null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + role))
                        );

                    authentication.setDetails(
                        new WebAuthenticationDetailsSource()
                            .buildDetails(request)
                    );

                    // 8. Injecter dans le contexte Spring Security
                    SecurityContextHolder.getContext()
                        .setAuthentication(authentication);
                }
            }

        } catch (Exception e) {
            // Token malformé ou expiré → on n'authentifie pas, Spring Security
            // retournera 401 automatiquement sur les routes protégées
            SecurityContextHolder.clearContext();
        }

        // 9. Continuer la chaîne de filtres
        filterChain.doFilter(request, response);
    }
}