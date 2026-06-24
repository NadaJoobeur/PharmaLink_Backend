package pharmalink.app.features.approvisionnements.dto;

import java.time.LocalDateTime;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
// Response payload returned for patient and pharmacy supply-request screens.
public class DemandeApprovisionnementResponse {

    private Long id;
    private Long patientId;
    private String patientNom;
    private String patientPrenom;
    private Long pharmacieId;
    private String pharmacieNom;
    private Long medicamentId;
    private String nomMedicament;
    private String formePharmaceutique;
    private String dose;
    private String unite;
    private Long ordonnanceId;
    private String ordonnanceImageUrl;
    private String statut;
    private String message;
    private String notePharmacien;
    private String delaiEstime;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}