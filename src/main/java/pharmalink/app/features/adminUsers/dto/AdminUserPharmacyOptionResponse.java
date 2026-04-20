package pharmalink.app.features.adminUsers.dto;

import lombok.Builder;
import lombok.Getter;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;

@Getter
@Builder
// Retourne une pharmacie eligible pour un flux de creation admin.
public class AdminUserPharmacyOptionResponse {

    private Long id;
    private String name;
    private String city;
    private StatutPharmacie status;
    private Long activePharmacienId;
    private String activePharmacienFullName;
}
