package pharmalink.app.modules.pharmacie.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;
import org.springframework.web.multipart.MultipartFile;

@Getter
@Setter
public class PharmacieRegisterRequest {

    // ── Informations pharmacie ────────────────────────────
    @NotBlank(message = "Le nom de la pharmacie est obligatoire")
    private String nom;

    @NotBlank(message = "Le téléphone de la pharmacie est obligatoire")
    private String telephone;

    @NotBlank(message = "Les horaires sont obligatoires")
    private String horaires;

    // ── Adresse ───────────────────────────────────────────
    @NotBlank(message = "Le numéro de bâtiment est obligatoire")
    private String numeroBatiment;

    @NotBlank(message = "La rue est obligatoire")
    private String rue;

    @NotBlank(message = "La ville est obligatoire")
    private String ville;

    @NotNull(message = "Le code postal est obligatoire")
    private Integer codePostal;

    @NotBlank(message = "Le pays est obligatoire")
    private String pays;

    // ── GPS ───────────────────────────────────────────────
    @NotNull(message = "La latitude est obligatoire")
    private Double latitude;

    @NotNull(message = "La longitude est obligatoire")
    private Double longitude;

    // ── Informations propriétaire ─────────────────────────
    @NotBlank(message = "Le nom du propriétaire est obligatoire")
    private String ownerNom;

    @NotBlank(message = "Le prénom du propriétaire est obligatoire")
    private String ownerPrenom;

    @NotBlank(message = "L'email du propriétaire est obligatoire")
    @Email(message = "Format email invalide")
    private String ownerEmail;

    @NotBlank(message = "Le téléphone du propriétaire est obligatoire")
    private String ownerTelephone;

    // ── Documents ─────────────────────────────────────────
    @NotNull(message = "Le document CNOPT est obligatoire")
    private MultipartFile cnopt;

    @NotNull(message = "L'autorisation est obligatoire")
    private MultipartFile autorisation;
}
