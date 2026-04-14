package pharmalink.app.domain.accounts.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import pharmalink.app.domain.accounts.model.Admin;

import java.util.Optional;

@Repository
// Fournit l'acces aux administrateurs stockes en base.
public interface AdminRepository extends JpaRepository<Admin, Long> {

    // UtilisÃ© par DataInitializer pour vÃ©rifier si admin existe dÃ©jÃ 
    boolean existsByEmail(String email);

    // UtilisÃ© par AdminService au login
    Optional<Admin> findByEmail(String email);
}
