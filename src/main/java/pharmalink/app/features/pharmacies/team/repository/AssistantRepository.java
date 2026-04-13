package pharmalink.app.features.pharmacies.team.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pharmalink.app.features.users.model.Assistant;

import java.util.List;
import java.util.Optional;

@Repository
// Fournit l'acces aux assistants rattaches aux pharmacies.
public interface AssistantRepository extends JpaRepository<Assistant, Long> {

    // Recherche un assistant par email pour Ã©viter les doublons.
    Optional<Assistant> findByEmail(String email);

    // VÃ©rifie rapidement si un email assistant existe dÃ©jÃ .
    boolean existsByEmail(String email);

    // Retourne les assistants crÃ©Ã©s pour une pharmacie donnÃ©e.
    List<Assistant> findAllByPharmacieIdOrderByDateInscriptionDesc(Long pharmacieId);
}
