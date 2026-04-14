package pharmalink.app.domain.accounts.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pharmalink.app.domain.accounts.model.Pharmacien;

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

}

