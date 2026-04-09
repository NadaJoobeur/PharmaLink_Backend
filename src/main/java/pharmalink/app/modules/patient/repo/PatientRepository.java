package pharmalink.app.modules.patient.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import pharmalink.app.modules.patient.model.Patient;

@Repository
public interface PatientRepository extends JpaRepository<Patient, Long> {
}
