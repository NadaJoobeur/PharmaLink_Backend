package pharmalink.app.features.pharmacyProfile.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

// Retourne les informations du profil pharmacie pour la page Ma pharmacie.
@Getter
@Builder
public class PharmacyProfileResponse {

    private Long id;
    private String nom;
    private String telephone;
    private String horaires;
    private Boolean estOuvert;
    private String numeroBatiment;
    private String rue;
    private String ville;
    private Integer codePostal;
    private String pays;
    private Double latitude;
    private Double longitude;
    private boolean cnoptUploaded;
    private boolean autorisationUploaded;
    private LocalDateTime dateMiseAJour;
}
