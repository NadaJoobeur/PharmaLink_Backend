package pharmalink.app.modules.pharmacien.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.modules.auth.model.Utilisateur;
import pharmalink.app.modules.pharmacie.model.Pharmacie;
import pharmalink.app.modules.auth.model.Role;
import pharmalink.app.modules.auth.model.StatutUtilisateur;

@Entity
@Table(name = "pharmaciens")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
@Getter
@Setter
@NoArgsConstructor
public class Pharmacien extends Utilisateur {

    // Lien vers la pharmacie validée
    @OneToOne
    @JoinColumn(name = "pharmacie_id", nullable = false)
    private Pharmacie pharmacie;

    // Constructeur utilisé après validation admin
    public Pharmacien(String email,
                      String password,
                      String nom,
                      String prenom,
                      String telephone,
                      Pharmacie pharmacie) {
        this.setEmail(email);
        this.setPassword(password);
        this.setNom(nom);
        this.setPrenom(prenom);
        this.setTelephone(telephone);
        this.setRole(Role.PHARMACIEN);
        this.setStatut(StatutUtilisateur.ACTIF);
        this.setCreatedByAdmin(false);
        this.pharmacie = pharmacie;
    }
}
