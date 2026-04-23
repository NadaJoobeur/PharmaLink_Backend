package pharmalink.app.security;

import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.Utilisateur;

// Centralise l acces au compte authentifie pour les services metier.
public interface CurrentUserService {

    // Resolves authenticated email from the current security context.
    String getAuthenticatedEmail();

    // Loads the authenticated user account from its email.
    Utilisateur getAuthenticatedUser();

    // Loads the authenticated patient account from its email.
    Patient getAuthenticatedPatient();

    // Returns the role of the authenticated user.
    Role getAuthenticatedRole();
}
