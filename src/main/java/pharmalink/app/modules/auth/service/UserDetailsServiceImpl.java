package pharmalink.app.modules.auth.service;

import pharmalink.app.modules.auth.model.Utilisateur;
import pharmalink.app.modules.auth.model.StatutUtilisateur;
import pharmalink.app.modules.auth.repo.UtilisateurRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UtilisateurRepository utilisateurRepository;

    @Override
    public UserDetails loadUserByUsername(String email)
            throws UsernameNotFoundException {

        Utilisateur utilisateur = utilisateurRepository
                .findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException(
                        "Utilisateur introuvable avec l'email : " + email
                ));

        boolean active = StatutUtilisateur.ACTIF.equals(utilisateur.getStatut());

        return User.withUsername(utilisateur.getEmail())
                .password(utilisateur.getPassword())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + utilisateur.getRole().name())))
                .disabled(!active)
                .build();
    }
}

