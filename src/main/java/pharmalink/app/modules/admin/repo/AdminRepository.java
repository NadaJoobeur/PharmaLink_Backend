package pharmalink.app.modules.admin.repo;

import pharmalink.app.modules.admin.model.Admin;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface AdminRepository extends JpaRepository<Admin, Long> {

    // Utilisé par DataInitializer pour vérifier si admin existe déjà
    boolean existsByEmail(String email);

    // Utilisé par AdminService au login
    Optional<Admin> findByEmail(String email);
}