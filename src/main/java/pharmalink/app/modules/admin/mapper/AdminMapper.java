package pharmalink.app.modules.admin.mapper;

import org.springframework.stereotype.Component;
import pharmalink.app.modules.admin.dto.AdminLoginResponse;
import pharmalink.app.modules.admin.model.Admin;

@Component
public class AdminMapper {

    /**
     * Convertit l'entité Admin en DTO de réponse après validation TOTP réussie.
     *
     * @param admin entité admin authentifiée
     * @param token JWT final avec les privilèges ROLE_ADMIN
     * @return DTO exposé au client
     */
    public AdminLoginResponse toAdminLoginResponse(Admin admin, String token) {
        return AdminLoginResponse.builder()
                .token(token)
                .email(admin.getEmail())
                .nom(admin.getNom())
                .prenom(admin.getPrenom())
                .role(admin.getRole().name())
                .build();
    }
}
