package pharmalink.app.modules.assistant.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.modules.assistant.model.Assistant;

import java.util.List;
import java.util.Optional;

@Repository
public interface AssistantRepository extends JpaRepository<Assistant, Long> {

    // Recherche un assistant par email pour éviter les doublons.
    Optional<Assistant> findByEmail(String email);

    // Vérifie rapidement si un email assistant existe déjà.
    boolean existsByEmail(String email);

    // Retourne les assistants créés pour une pharmacie donnée.
    List<Assistant> findAllByPharmacieIdOrderByDateInscriptionDesc(Long pharmacieId);
}
