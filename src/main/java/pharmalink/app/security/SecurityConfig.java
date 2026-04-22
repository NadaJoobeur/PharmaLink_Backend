package pharmalink.app.security;

import lombok.RequiredArgsConstructor;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity          // permet @PreAuthorize dans les controllers
@RequiredArgsConstructor
// Configure la securite HTTP, l'authentification et le CORS de l'application.
public class SecurityConfig {

    private final JwtFilter jwtFilter;
    private final UserDetailsServiceImpl userDetailsService;

    // â”€â”€ ChaÃ®ne de filtres principale â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    @Bean
// Definit la chaine de filtres et les regles d'acces de l'API.
    public SecurityFilterChain securityFilterChain(HttpSecurity http)
            throws Exception {

        http
            // CORS (Cross-Origin Resource Sharing) pour autoriser Angular Ã  communiquer avec notre API
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            // DÃ©sactiver CSRF (on utilise JWT, pas de sessions)
            .csrf(AbstractHttpConfigurer::disable)

            // Pas de session cÃ´tÃ© serveur (stateless)
            .sessionManagement(session -> session
                .sessionCreationPolicy(SessionCreationPolicy.STATELESS)
            )

            // DÃ©finir les routes
            .authorizeHttpRequests(auth -> auth

                // Routes publiques (login / register)
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/admin/login", "/api/admin/verify-totp").permitAll()
                .requestMatchers("/api/admin/qr-code").permitAll()   // â† ajouter
                .requestMatchers("/api/pharmacie/register").permitAll()
                .requestMatchers("/v3/api-docs/**", "/swagger-ui/**", "/swagger-ui.html").permitAll()
                .requestMatchers("/error").permitAll()
                
                // Routes par rÃ´le
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                .requestMatchers("/api/pharmacien/**").hasRole("PHARMACIEN")
                .requestMatchers("/api/patient/**").hasRole("PATIENT")
                .requestMatchers("/api/assistant/**").hasRole("ASSISTANT")
                .requestMatchers("/api/medications/**", "/api/reservations/**", "/api/notifications/**")
                    .hasAnyRole("PATIENT", "PHARMACIEN", "ASSISTANT")
                .requestMatchers("/api/reclamations/**").hasAnyRole("PATIENT", "PHARMACIEN", "ASSISTANT")

                // Tout le reste â†’ authentifiÃ©
                .anyRequest().authenticated()
            )

            // Brancher notre provider d'authentification
            .authenticationProvider(authenticationProvider())

            // Ajouter JwtFilter AVANT le filtre Spring Security par dÃ©faut
            .addFilterBefore(jwtFilter,
                UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    // â”€â”€ Password encoder (BCrypt) â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    @Bean
// Expose l'encodeur de mot de passe utilise par l'application.
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    // â”€â”€ Authentication provider â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    @Bean
// Construit le provider d'authentification base sur les utilisateurs charges.
    public AuthenticationProvider authenticationProvider() {
        DaoAuthenticationProvider provider = new DaoAuthenticationProvider();
        provider.setUserDetailsService(userDetailsService);
        provider.setPasswordEncoder(passwordEncoder());
        return provider;
    }

    // â”€â”€ Authentication manager (utilisÃ© dans AuthServiceImpl) â”€
    @Bean
// Expose le gestionnaire d'authentification Spring au reste de l'application.
    public AuthenticationManager authenticationManager(
            AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }
    @Bean
// Definit la configuration CORS autorisee pour le frontend.
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();

        config.setAllowedOrigins(List.of("http://localhost:4200"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
