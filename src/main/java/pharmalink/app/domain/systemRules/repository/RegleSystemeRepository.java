package pharmalink.app.domain.systemRules.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pharmalink.app.domain.systemRules.model.RegleSysteme;

import java.util.Optional;

// Accede aux regles systeme stockees en base.
public interface RegleSystemeRepository extends JpaRepository<RegleSysteme, Long> {

    // Retourne la configuration la plus recente.
    Optional<RegleSysteme> findTopByOrderByDateMiseAJourDesc();
}
