package pharmalink.app.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import pharmalink.app.shared.jwt.JwtUtil;

@Component
@RequiredArgsConstructor
// Intercepte chaque requete pour extraire et valider le JWT fourni.
public class JwtFilter extends OncePerRequestFilter {

    private static final Logger LOGGER = LoggerFactory.getLogger(JwtFilter.class);

    private final JwtUtil jwtUtil;
    private final UserDetailsServiceImpl userDetailsService;

    @Override
    // Hydrates Spring Security with fresh user authorities loaded from the database.
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = authHeader.substring(7);

        try {
            String email = jwtUtil.extractEmail(token);

            if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                if (!jwtUtil.isTokenValid(token, email)) {
                    LOGGER.warn("Rejected JWT for {} because token validation failed.", request.getRequestURI());
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid authentication token.");
                    return;
                }

                if (jwtUtil.isTempToken(token)) {
                    LOGGER.warn("Rejected temporary token on protected endpoint {}.", request.getRequestURI());
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Temporary token cannot access this endpoint.");
                    return;
                }

                UserDetails userDetails = userDetailsService.loadUserByUsername(email);

                if (!userDetails.isEnabled() || !userDetails.isAccountNonLocked()) {
                    LOGGER.warn("Rejected JWT for {} because the account is inactive or suspended.", email);
                    SecurityContextHolder.clearContext();
                    response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Account is inactive or suspended.");
                    return;
                }

                UsernamePasswordAuthenticationToken authentication =
                        new UsernamePasswordAuthenticationToken(
                                userDetails.getUsername(),
                                null,
                                userDetails.getAuthorities()
                        );

                authentication.setDetails(
                        new WebAuthenticationDetailsSource().buildDetails(request)
                );

                SecurityContextHolder.getContext().setAuthentication(authentication);
            }
        } catch (Exception exception) {
            LOGGER.warn(
                    "Failed to authenticate JWT on {}: {}",
                    request.getRequestURI(),
                    exception.getMessage(),
                    exception
            );
            SecurityContextHolder.clearContext();
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Invalid authentication token.");
            return;
        }

        filterChain.doFilter(request, response);
    }
}
