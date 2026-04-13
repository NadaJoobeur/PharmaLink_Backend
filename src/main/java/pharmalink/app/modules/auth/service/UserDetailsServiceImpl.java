package pharmalink.app.modules.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import pharmalink.app.modules.assistant.model.Assistant;
import pharmalink.app.modules.auth.model.StatutUtilisateur;
import pharmalink.app.modules.auth.model.Utilisateur;
import pharmalink.app.modules.auth.repo.UtilisateurRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Ce service charge les informations de l'utilisateur pour Spring Security.
 * Il prépare aussi les rôles et permissions utilisés pendant l'authentification.
 */
@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    /**
     * Cette méthode charge l'utilisateur par son email.
     * Elle construit ensuite les authorities selon son rôle et ses permissions.
     */
    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Utilisateur introuvable avec l'email : " + email
                ));

        List<SimpleGrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("ROLE_" + utilisateur.getRole().name()));

        if (utilisateur instanceof Assistant assistant) {
            assistant.getPermissions().forEach(permission ->
                    authorities.add(new SimpleGrantedAuthority("PERM_" + permission.name()))
            );
        }

        boolean enabled = utilisateur.getStatut() == StatutUtilisateur.ACTIF;

        return new User(
                utilisateur.getEmail(),
                utilisateur.getPassword(),
                enabled,
                true,
                true,
                true,
                authorities
        );
    }
}
