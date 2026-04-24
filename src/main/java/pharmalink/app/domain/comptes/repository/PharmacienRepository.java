package pharmalink.app.domain.comptes.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.comptes.model.Pharmacien;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;

import java.util.List;
import java.util.Optional;

@Repository
// Fournit l'acces aux pharmaciens rattaches aux pharmacies actives.
public interface PharmacienRepository extends JpaRepository<Pharmacien, Long> {

    // Recherche un pharmacien a partir de son email.
    Optional<Pharmacien> findByEmail(String email);

    // Verifie si un pharmacien existe deja pour cet email.
    boolean existsByEmail(String email);

    // Verifie si une pharmacie possede deja un pharmacien rattache.
    boolean existsByPharmacieId(Long pharmacieId);

    // Recherche le pharmacien proprietaire rattache a une pharmacie.
    Optional<Pharmacien> findByPharmacieId(Long pharmacieId);

    // Recherche le pharmacien actif principal d une pharmacie.
    Optional<Pharmacien> findFirstByPharmacieIdAndStatut(Long pharmacieId, StatutUtilisateur statut);
    // Recherche tous les pharmaciens rattaches a une pharmacie.
    List<Pharmacien> findAllByPharmacieId(Long pharmacieId);

}
