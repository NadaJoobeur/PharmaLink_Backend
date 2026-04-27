package pharmalink.app.domain.comptes.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pharmalink.app.domain.comptes.model.Assistant;

import java.util.List;
import java.util.Optional;

@Repository
// Fournit l'acces aux assistants rattaches aux pharmacies.
public interface AssistantRepository extends JpaRepository<Assistant, Long> {

    // Recherche un assistant par email pour eviter les doublons.
    Optional<Assistant> findByEmail(String email);

    // Verifie rapidement si un email assistant existe deja.
    boolean existsByEmail(String email);

    // Retourne les assistants crees pour une pharmacie donnee.
    List<Assistant> findAllByPharmacieIdOrderByDateInscriptionDesc(Long pharmacieId);

    // Recherche un assistant appartenant a la pharmacie du pharmacien connecte.
    Optional<Assistant> findByIdAndPharmacieId(Long id, Long pharmacieId);
}
