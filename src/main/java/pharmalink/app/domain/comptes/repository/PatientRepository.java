package pharmalink.app.domain.comptes.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pharmalink.app.domain.comptes.model.Patient;

@Repository
// Fournit l'acces CRUD aux patients stockes en base.
public interface PatientRepository extends JpaRepository<Patient, Long> {

    // Recherche un patient a partir de son email.
    Optional<Patient> findByEmail(String email);
}
