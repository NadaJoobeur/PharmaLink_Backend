package pharmalink.app.features.adminUsers.service;

import pharmalink.app.features.adminUsers.dto.RoleChangeRequest;
import pharmalink.app.features.adminUsers.dto.RoleChangeResponse;

// Declare le contrat du service de changement de role utilisateur par l admin.
public interface RoleChangeService {

    // Change le role d un utilisateur de maniere definitive ou temporaire.
    RoleChangeResponse changeRole(String currentAdminEmail, Long userId, RoleChangeRequest request);
}
