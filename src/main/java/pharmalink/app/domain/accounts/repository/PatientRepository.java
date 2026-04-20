package pharmalink.app.domain.accounts.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.domain.accounts.model.Patient;

import java.util.Optional;

@Repository
// Fournit l'acces CRUD aux patients stockes en base.
public interface PatientRepository extends JpaRepository<Patient, Long> {

    // Recherche un patient a partir de son email.
    Optional<Patient> findByEmail(String email);
}
