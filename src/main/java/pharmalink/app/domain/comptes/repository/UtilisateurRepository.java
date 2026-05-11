package pharmalink.app.domain.comptes.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pharmalink.app.domain.comptes.model.Utilisateur;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
// Fournit l acces commun aux utilisateurs de la plateforme.
public interface UtilisateurRepository extends JpaRepository<Utilisateur, Long> {

    // Charge un utilisateur par email pour l authentification.
    Optional<Utilisateur> findByEmail(String email);

    // Charge un utilisateur par email sans sensibilite a la casse.
    Optional<Utilisateur> findByEmailIgnoreCase(String email);

    // Recherche un utilisateur a partir de son token de verification email.
    Optional<Utilisateur> findByEmailVerificationToken(String token);

    // Recherche un utilisateur a partir de son token de reinitialisation.
    Optional<Utilisateur> findByPasswordResetToken(String token);

    // Verifie rapidement si un email existe deja.
    boolean existsByEmail(String email);

    // Verifie rapidement si un email existe deja sans tenir compte de la casse.
    boolean existsByEmailIgnoreCase(String email);

    // Retourne tous les utilisateurs sauf celui portant cet email.
    List<Utilisateur> findAllByEmailNotOrderByDateInscriptionDesc(String email);

    // Retourne un utilisateur par id s il n est pas l admin courant.
    Optional<Utilisateur> findByIdAndEmailNot(Long id, String email);

    // Verifie si un autre utilisateur possede deja cet email.
    boolean existsByEmailAndIdNot(String email, Long id);

    // Retourne les utilisateurs dont le role temporaire a expire, utilise par le scheduler de revocation.
    List<Utilisateur> findAllByRoleTemporaireActifTrueAndDateFinRoleTemporaireIsLessThanEqual(LocalDateTime dateActuelle);
}
