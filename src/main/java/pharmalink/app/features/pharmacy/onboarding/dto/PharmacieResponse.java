package pharmalink.app.features.pharmacy.onboarding.dto;

import lombok.Builder;
import lombok.Getter;
import pharmalink.app.domain.comptes.model.AccountDisplayStatus;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;

import java.time.LocalDateTime;

// Ce fichier décrit la réponse renvoyée au frontend pour une pharmacie.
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
    private AccountDisplayStatus ownerActivationStatus;
    private LocalDateTime dateEnvoiLienActivation;
    private Boolean invitationExpiree;
    private LocalDateTime dateCreation;
    private LocalDateTime dateMiseAJour;
    private String motifRefus;
}
