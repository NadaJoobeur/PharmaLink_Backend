package pharmalink.app.modules.patient.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.modules.auth.model.Role;
import pharmalink.app.modules.auth.model.StatutUtilisateur;
import pharmalink.app.modules.auth.model.Utilisateur;

@Entity
@Table(name = "patients")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
@Getter
@Setter
@NoArgsConstructor
public class Patient extends Utilisateur {

    @Column(nullable = false)
    private Double latitude;

    @Column(nullable = false)
    private Double longitude;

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
