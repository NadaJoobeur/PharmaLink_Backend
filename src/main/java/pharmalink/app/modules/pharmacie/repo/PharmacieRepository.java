package pharmalink.app.modules.pharmacie.repo;

import pharmalink.app.modules.pharmacie.model.Pharmacie;
import pharmalink.app.modules.pharmacie.model.StatutPharmacie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface PharmacieRepository extends JpaRepository<Pharmacie, Long> {

    // Vérifier si une demande existe déjà pour cet email
    boolean existsByOwnerEmail(String ownerEmail);

    // Lister les demandes par statut (utilisé par l'admin)
    List<Pharmacie> findByStatut(StatutPharmacie statut);

    // Trouver par email propriétaire (utilisé après validation)
    Optional<Pharmacie> findByOwnerEmail(String ownerEmail);
}