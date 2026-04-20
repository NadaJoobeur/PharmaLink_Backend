package pharmalink.app.features.adminUsers.dto;

import lombok.Builder;
import lombok.Getter;

// Retourne le resultat standard d une creation admin-driven.
@Getter
@Builder
public class AdminUserCreationResponse {

    private String message;
    private Long userId;
    private String role;
    private Long pharmacieId;
    private Long replacedUserId;
    private Boolean createdByAdmin;
    private String generatedPassword;
    private Boolean emailSent;
}
