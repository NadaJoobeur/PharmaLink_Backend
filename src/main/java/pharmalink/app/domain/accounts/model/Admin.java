package pharmalink.app.domain.accounts.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "admins")
@PrimaryKeyJoinColumn(name = "utilisateur_id")
@Getter
@Setter
@NoArgsConstructor
// Represente l'administrateur de la plateforme et ses informations TOTP.
public class Admin extends Utilisateur {

    @Column(name = "totp_secret")
    private String totpSecret;

    // Constructeur utilisÃ© par DataInitializer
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
