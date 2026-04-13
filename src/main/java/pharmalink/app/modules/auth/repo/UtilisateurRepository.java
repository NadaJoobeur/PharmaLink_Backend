package pharmalink.app.modules.auth.repo;

import pharmalink.app.modules.auth.model.Utilisateur;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long>{
  // Utilisé par Spring Security pour charger l'utilisateur au login
    Optional<Utilisateur> findByEmail(String email);

    Optional<Utilisateur> findByEmailVerificationToken(String token);

    Optional<Utilisateur> findByPasswordResetToken(String token);

    // Utile pour la validation au register (vérifier si email déjà pris)
    boolean existsByEmail(String email);   
}
