package pharmalink.app.features.users.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pharmalink.app.features.users.model.Patient;

@Repository
// Fournit l'acces CRUD aux patients stockes en base.
public interface PatientRepository extends JpaRepository<Patient, Long> {
}
