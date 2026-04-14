package pharmalink.app.security;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import pharmalink.app.domain.accounts.model.Assistant;
import pharmalink.app.domain.accounts.model.StatutUtilisateur;
import pharmalink.app.domain.accounts.model.Utilisateur;
import pharmalink.app.domain.accounts.repository.UtilisateurRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Ce service charge les informations de l'utilisateur pour Spring Security.
 * Il prÃ©pare aussi les rÃ´les et permissions utilisÃ©s pendant l'authentification.
 */
@Service
@RequiredArgsConstructor
// Charge les utilisateurs et leurs authorities pour Spring Security.
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    /**
     * Cette mÃ©thode charge l'utilisateur par son email.
     * Elle construit ensuite les authorities selon son rÃ´le et ses permissions.
     */
    @Override
// Charge un utilisateur par email et construit ses authorities de securite.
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
