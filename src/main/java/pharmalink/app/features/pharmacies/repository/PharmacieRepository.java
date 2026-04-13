package pharmalink.app.features.pharmacies.repository;

import pharmalink.app.features.pharmacies.model.Pharmacie;
import pharmalink.app.features.pharmacies.model.StatutPharmacie;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
// Fournit l'acces aux pharmacies stockees en base de donnees.
public interface PharmacieRepository extends JpaRepository<Pharmacie, Long> {

    // VÃ©rifier si une demande existe dÃ©jÃ  pour cet email
    boolean existsByOwnerEmail(String ownerEmail);

    // Lister les demandes par statut (utilisÃ© par l'admin)
    List<Pharmacie> findByStatut(StatutPharmacie statut);

    // Trouver par email propriÃ©taire (utilisÃ© aprÃ¨s validation)
    Optional<Pharmacie> findByOwnerEmail(String ownerEmail);
}
