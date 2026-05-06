package pharmalink.app.domain.pharmacies.repository;

import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
// Fournit l'acces aux pharmacies stockees en base de donnees.
public interface PharmacieRepository extends JpaRepository<Pharmacie, Long> {

    boolean existsByOwnerEmail(String ownerEmail);

    boolean existsByOwnerEmailIgnoreCase(String ownerEmail);

    List<Pharmacie> findByStatut(StatutPharmacie statut);

    List<Pharmacie> findByStatutInOrderByNomAsc(Collection<StatutPharmacie> statuts);

    Optional<Pharmacie> findByOwnerEmail(String ownerEmail);

    Optional<Pharmacie> findByOwnerEmailIgnoreCase(String ownerEmail);

    Optional<Pharmacie> findFirstByNomIgnoreCase(String nom);
}
