package pharmalink.app.domain.comptes.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "patients")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
@Getter
@Setter
@NoArgsConstructor

// Represente un patient et ses coordonnees utiles aux recherches locales.
public class Patient extends Utilisateur {

    @Column
    private Double latitude;

    @Column
    private Double longitude;

    // Initialise un patient avec ses informations de compte et sa localisation.
    @Column
    private LocalDate birthDate;

    @Column
    private String address;

    @Column
    private String city;

    @Column
    private String postalCode;

// Initialise un patient avec ses informations de compte et sa localisation.
    public Patient(String email,
                   String password,
                   String nom,
                   String prenom,
                   String telephone,
                   Double latitude,
                   Double longitude) {
        this.setEmail(email);
        this.setPassword(password);
        this.setNom(nom);
        this.setPrenom(prenom);
        this.setTelephone(telephone);
        this.setRole(Role.PATIENT);
        this.setStatut(StatutUtilisateur.ACTIF);
        this.setCreatedByAdmin(false);
        this.latitude = latitude;
        this.longitude = longitude;
    }
}
