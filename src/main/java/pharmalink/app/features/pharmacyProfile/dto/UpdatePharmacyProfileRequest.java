package pharmalink.app.features.pharmacyProfile.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

// Transporte les champs modifiables du profil pharmacie.
@Getter
@Setter
public class UpdatePharmacyProfileRequest {

    @NotBlank(message = "Le nom de la pharmacie est obligatoire")
    private String nom;

    @NotBlank(message = "Le telephone de la pharmacie est obligatoire")
    private String telephone;

    @NotBlank(message = "Les horaires sont obligatoires")
    private String horaires;

    @NotBlank(message = "Le numero de batiment est obligatoire")
    private String numeroBatiment;

    @NotBlank(message = "La rue est obligatoire")
    private String rue;

    @NotBlank(message = "La ville est obligatoire")
    private String ville;

    @NotNull(message = "Le code postal est obligatoire")
    private Integer codePostal;

    @NotBlank(message = "Le pays est obligatoire")
    private String pays;

    @NotNull(message = "La latitude est obligatoire")
    private Double latitude;

    @NotNull(message = "La longitude est obligatoire")
    private Double longitude;
}
