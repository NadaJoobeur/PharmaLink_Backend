package pharmalink.app.features.pharmacies.onboarding.dto;

import lombok.Builder;
import lombok.Getter;
import pharmalink.app.features.pharmacies.model.StatutPharmacie;

import java.time.LocalDateTime;

// Ce fichier dÃ©crit la rÃ©ponse renvoyÃ©e au frontend pour une pharmacie.
// Il expose aussi l'Ã©tat calculÃ© de l'invitation pour simplifier l'affichage dans le modal.
@Getter
@Builder
// Transporte les informations d'une pharmacie vers les ecrans admin et frontend.
public class PharmacieResponse {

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

    private String ownerNom;
    private String ownerPrenom;
    private String ownerEmail;
    private String ownerTelephone;

    private StatutPharmacie statut;
    private LocalDateTime dateEnvoiLienActivation;
    private Boolean invitationExpiree;
    private LocalDateTime dateCreation;
    private LocalDateTime dateMiseAJour;
    private String motifRefus;
}
