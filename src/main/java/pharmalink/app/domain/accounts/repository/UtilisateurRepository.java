package pharmalink.app.domain.accounts.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pharmalink.app.domain.accounts.model.Utilisateur;

import java.util.Optional;

@Repository
// Fournit l'acces commun aux utilisateurs de la plateforme.
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long>{
  // UtilisÃ© par Spring Security pour charger l'utilisateur au login
    Optional<Utilisateur> findByEmail(String email);

// Recherche un utilisateur a partir de son token de verification email.
    Optional<Utilisateur> findByEmailVerificationToken(String token);

// Recherche un utilisateur a partir de son token de reinitialisation.
    Optional<Utilisateur> findByPasswordResetToken(String token);

    // Utile pour la validation au register (vÃ©rifier si email dÃ©jÃ  pris)
    boolean existsByEmail(String email);   
}
