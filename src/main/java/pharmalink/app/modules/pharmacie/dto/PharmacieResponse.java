package pharmalink.app.modules.pharmacie.dto;

import lombok.Builder;
import lombok.Getter;
import pharmalink.app.modules.pharmacie.model.StatutPharmacie;

import java.time.LocalDateTime;

// Ce fichier décrit la réponse renvoyée au frontend pour une pharmacie.
// Il expose aussi l'état calculé de l'invitation pour simplifier l'affichage dans le modal.
@Getter
@Builder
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
