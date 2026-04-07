package pharmalink.app.modules.pharmacie.dto;

import lombok.Builder;
import lombok.Getter;
import pharmalink.app.modules.pharmacie.model.StatutPharmacie;

import java.time.LocalDateTime;

@Getter
@Builder
public class PharmacieResponse {

    private Long id;

    // ── Informations pharmacie ────────────────────────────
    private String nom;
    private String telephone;
    private String horaires;
    private Boolean estOuvert;
    private Boolean estValide;

    // ── Adresse ───────────────────────────────────────────
    private String numeroBatiment;
    private String rue;
    private String ville;
    private Integer codePostal;
    private String pays;

    // ── GPS ───────────────────────────────────────────────
    private Double latitude;
    private Double longitude;

    // ── Informations propriétaire ─────────────────────────
    private String ownerNom;
    private String ownerPrenom;
    private String ownerEmail;
    private String ownerTelephone;

    // ── Workflow ──────────────────────────────────────────
    private StatutPharmacie statut;
    private LocalDateTime dateCreation;
    private LocalDateTime dateMiseAJour;
    private String motifRefus;
}
