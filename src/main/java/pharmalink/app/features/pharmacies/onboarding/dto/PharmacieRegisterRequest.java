package pharmalink.app.features.pharmacies.onboarding.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
// Regroupe les donnees et les fichiers necessaires a l'inscription d'une pharmacie.
public class PharmacieRegisterRequest {

    // â”€â”€ Informations pharmacie â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    @NotBlank(message = "Le nom de la pharmacie est obligatoire")
    private String nom;

    @NotBlank(message = "Le tÃ©lÃ©phone de la pharmacie est obligatoire")
    private String telephone;

    @NotBlank(message = "Les horaires sont obligatoires")
    private String horaires;

    // â”€â”€ Adresse â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    @NotBlank(message = "Le numÃ©ro de bÃ¢timent est obligatoire")
    private String numeroBatiment;

    @NotBlank(message = "La rue est obligatoire")
    private String rue;

    @NotBlank(message = "La ville est obligatoire")
    private String ville;

    @NotNull(message = "Le code postal est obligatoire")
    private Integer codePostal;

    @NotBlank(message = "Le pays est obligatoire")
    private String pays;

    // â”€â”€ GPS â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    @NotNull(message = "La latitude est obligatoire")
    private Double latitude;

    @NotNull(message = "La longitude est obligatoire")
    private Double longitude;

    // â”€â”€ Informations propriÃ©taire â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    @NotBlank(message = "Le nom du propriÃ©taire est obligatoire")
    private String ownerNom;

    @NotBlank(message = "Le prÃ©nom du propriÃ©taire est obligatoire")
    private String ownerPrenom;

    @NotBlank(message = "L'email du propriÃ©taire est obligatoire")
    @Email(message = "Format email invalide")
    private String ownerEmail;

    @NotBlank(message = "Le tÃ©lÃ©phone du propriÃ©taire est obligatoire")
    private String ownerTelephone;

    // â”€â”€ Documents â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€â”€
    @NotNull(message = "Le document CNOPT est obligatoire")
    private MultipartFile cnopt;

    @NotNull(message = "L'autorisation est obligatoire")
    private MultipartFile autorisation;
}
