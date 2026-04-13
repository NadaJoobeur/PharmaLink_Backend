package pharmalink.app.features.users.model;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.features.pharmacies.model.Pharmacie;

@Entity
@Table(name = "pharmaciens")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
@Getter
@Setter
@NoArgsConstructor
// Represente le pharmacien proprietaire rattache a une pharmacie active.
public class Pharmacien extends EmployePharmacie {

// Initialise un pharmacien avec ses informations de compte et sa pharmacie.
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
        this.setPharmacie(pharmacie);
    }
}
