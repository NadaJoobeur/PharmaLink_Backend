package pharmalink.app.features.adminUsers.dto;

import java.util.List;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Regroupe la liste admin des utilisateurs et ses statistiques.
public class AdminUsersListResponse {

    private List<AdminUserSummaryResponse> users;
    private AdminUsersStatsResponse stats;
}
