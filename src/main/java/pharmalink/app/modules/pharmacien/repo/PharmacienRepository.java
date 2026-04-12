package pharmalink.app.modules.pharmacien.repo;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pharmalink.app.modules.pharmacien.model.Pharmacien;

import java.util.Optional;

@Repository
public interface PharmacienRepository extends JpaRepository<Pharmacien, Long> {

    Optional<Pharmacien> findByEmail(String email);

    boolean existsByEmail(String email);

    boolean existsByPharmacieId(Long pharmacieId);

}