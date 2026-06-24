package pharmalink.app.domain.approvisionnements.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.approvisionnements.model.DemandeApprovisionnement;
import pharmalink.app.domain.approvisionnements.model.StatutDemande;

@Repository
// Provides persistence access for patient supply requests.
public interface DemandeApprovisionnementRepository extends JpaRepository<DemandeApprovisionnement, Long> {

    @Query("""
            SELECT d FROM DemandeApprovisionnement d
            LEFT JOIN FETCH d.medicament
            LEFT JOIN FETCH d.pharmacie
            LEFT JOIN FETCH d.ordonnance
            WHERE d.patient.id = :patientId
            ORDER BY d.createdAt DESC
            """)
    List<DemandeApprovisionnement> findByPatientIdOrderByCreatedAtDesc(
            @Param("patientId") Long patientId);

    @Query("""
            SELECT d FROM DemandeApprovisionnement d
            LEFT JOIN FETCH d.medicament
            LEFT JOIN FETCH d.patient
            LEFT JOIN FETCH d.ordonnance
            WHERE d.pharmacie.id = :pharmacieId
            ORDER BY d.createdAt DESC
            """)
    List<DemandeApprovisionnement> findByPharmacieIdOrderByCreatedAtDesc(
            @Param("pharmacieId") Long pharmacieId);

    @Query("""
            SELECT d FROM DemandeApprovisionnement d
            LEFT JOIN FETCH d.medicament
            LEFT JOIN FETCH d.patient
            LEFT JOIN FETCH d.pharmacie
            LEFT JOIN FETCH d.ordonnance
            WHERE d.id = :id
            """)
    Optional<DemandeApprovisionnement> findByIdWithDetails(@Param("id") Long id);

    @Query("""
            SELECT d FROM DemandeApprovisionnement d
            WHERE d.patient.id = :patientId
              AND d.pharmacie.id = :pharmacieId
              AND d.medicament.id = :medicamentId
              AND d.statut IN :statuts
            """)
    Optional<DemandeApprovisionnement> findActiveByPatientPharmacieEtMedicament(
            @Param("patientId") Long patientId,
            @Param("pharmacieId") Long pharmacieId,
            @Param("medicamentId") Long medicamentId,
            @Param("statuts") List<StatutDemande> statuts);

    @Query("""
            SELECT d FROM DemandeApprovisionnement d
            WHERE d.patient.id = :patientId
              AND d.pharmacie.id = :pharmacieId
              AND LOWER(d.nomMedicamentLibre) = LOWER(:nomLibre)
              AND LOWER(COALESCE(d.formePharmaceutique, '')) = LOWER(COALESCE(:formePharmaceutique, ''))
              AND LOWER(COALESCE(d.dose, '')) = LOWER(COALESCE(:dose, ''))
              AND LOWER(COALESCE(d.unite, '')) = LOWER(COALESCE(:unite, ''))
              AND d.statut IN :statuts
            """)
    Optional<DemandeApprovisionnement> findActiveByPatientPharmacieEtNomLibre(
            @Param("patientId") Long patientId,
            @Param("pharmacieId") Long pharmacieId,
            @Param("nomLibre") String nomLibre,
            @Param("formePharmaceutique") String formePharmaceutique,
            @Param("dose") String dose,
            @Param("unite") String unite,
            @Param("statuts") List<StatutDemande> statuts);

    @Query("""
            SELECT d FROM DemandeApprovisionnement d
            LEFT JOIN FETCH d.medicament
            LEFT JOIN FETCH d.patient
            LEFT JOIN FETCH d.pharmacie
            LEFT JOIN FETCH d.ordonnance
            WHERE d.pharmacie.id = :pharmacieId
              AND d.statut = :statut
            ORDER BY d.createdAt ASC
            """)
    List<DemandeApprovisionnement> findByPharmacieIdAndStatutOrderByCreatedAtAsc(
            @Param("pharmacieId") Long pharmacieId,
            @Param("statut") StatutDemande statut);
}