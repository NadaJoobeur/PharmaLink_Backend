package pharmalink.app.features.shared.service;

import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;

// Resolves the authenticated user from the security context.
public interface ProviderUtilisateurConnecte {

    /**
     * Returns the authenticated user email from the security context.
     */
    String getAuthenticatedEmail();

    /**
     * Returns the authenticated user entity.
     */
    Utilisateur getAuthenticatedUser();

    /**
     * Returns the authenticated user role.
     */
    Role getAuthenticatedRole();
}