package pharmalink.app.features.shared.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;

@Service
@RequiredArgsConstructor
// Default implementation to resolve current authenticated user details.
public class ProviderUtilisateurConnecteImpl implements ProviderUtilisateurConnecte {

    private final UtilisateurRepository utilisateurRepository;

    @Override
// Resolves authenticated email from current security context.
    public String getAuthenticatedEmail() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || authentication.getName() == null || authentication.getName().isBlank()) {
            throw new UnauthorizedException("Authentication is required.");
        }
        return authentication.getName();
    }

    @Override
// Resolves the authenticated user account from email.
    public Utilisateur getAuthenticatedUser() {
        String email = getAuthenticatedEmail();
        return utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Authenticated account not found."));
    }

    @Override
// Resolves the authenticated role from the loaded user.
    public Role getAuthenticatedRole() {
        return getAuthenticatedUser().getRole();
    }
}