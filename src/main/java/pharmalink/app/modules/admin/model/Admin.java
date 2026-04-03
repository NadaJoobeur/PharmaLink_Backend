package pharmalink.app.modules.admin.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import pharmalink.app.modules.auth.model.Utilisateur;
import pharmalink.app.modules.auth.model.Role;
import pharmalink.app.modules.auth.model.StatutUtilisateur;

@Entity
@Table(name = "admins")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
@Getter
@Setter
@NoArgsConstructor
public class Admin extends Utilisateur {

    @Column(name = "totp_secret")
    private String totpSecret;

    // Constructeur utilisé par DataInitializer
    public Admin(String email,
                 String password,
                 String nom,
                 String prenom) {
        this.setEmail(email);
        this.setPassword(password);
        this.setNom(nom);
        this.setPrenom(prenom);
        this.setRole(Role.ADMIN);
        this.setStatut(StatutUtilisateur.ACTIF);
        this.setCreatedByAdmin(false);
    }
}