package pharmalink.app.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Ce service charge les informations de l'utilisateur pour Spring Security.
 * Il prépare aussi les roles et permissions utilisées pendant l'authentification.
 */
@Service
@RequiredArgsConstructor
// Charge les utilisateurs et leurs authorities pour Spring Security.
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    /**
     * Cette méthode charge l'utilisateur par son email.
     * Elle construit ensuite les authorities selon son role et ses permissions.
     */
    
// Charge un utilisateur par email et construit ses authorities de securite.
    @Override
public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
    String normalizedEmail = email == null ? null : email.trim().toLowerCase(Locale.ROOT);

    Utilisateur utilisateur = utilisateurRepository
            .findByEmail(normalizedEmail)
            .orElseThrow(() -> new UsernameNotFoundException(
                    "Utilisateur introuvable avec l'email : " + normalizedEmail
            ));

    List<SimpleGrantedAuthority> authorities = new ArrayList<>();
    authorities.add(new SimpleGrantedAuthority("ROLE_" + utilisateur.getRole().name()));

    if (utilisateur instanceof Assistant assistant) {
        assistant.getPermissions().forEach(permission ->
                authorities.add(new SimpleGrantedAuthority("PERM_" + permission.name()))
        );
    }

    boolean enabled = utilisateur.getStatut() == StatutUtilisateur.ACTIF;
    boolean accountNonLocked = utilisateur.getStatut() != StatutUtilisateur.SUSPENDED;

    return new User(
            utilisateur.getEmail(),
            utilisateur.getPassword(),
            enabled,
            true,
            true,
            accountNonLocked,
            authorities
    );
}
}
