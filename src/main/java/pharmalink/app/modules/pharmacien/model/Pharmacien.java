package pharmalink.app.modules.pharmacien.model;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.modules.auth.model.EmployePharmacie;
import pharmalink.app.modules.auth.model.Role;
import pharmalink.app.modules.auth.model.StatutUtilisateur;
import pharmalink.app.modules.pharmacie.model.Pharmacie;

@Entity
@Table(name = "pharmaciens")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
@Getter
@Setter
@NoArgsConstructor
public class Pharmacien extends EmployePharmacie {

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
