package pharmalink.app.features.adminUsers.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Transporte les compteurs de la page admin des utilisateurs.
public class AdminUsersStatsResponse {

    private long total;
    private long admins;
    private long patients;
    private long pharmaciens;
    private long assistants;
    private long actifs;
    private long inactifs;
    private long suspended;
}
