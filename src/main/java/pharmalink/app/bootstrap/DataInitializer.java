package pharmalink.app.bootstrap;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import pharmalink.app.domain.accounts.model.Admin;
import pharmalink.app.domain.accounts.repository.AdminRepository;

@Slf4j
@Component
@RequiredArgsConstructor
// Initialise les donnees critiques de l'application au demarrage.
public class DataInitializer implements ApplicationRunner {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    @Value("${admin.email}")
    private String adminEmail;

    @Value("${admin.password}")
    private String adminPassword;

    @Value("${admin.nom}")
    private String adminNom;

    @Value("${admin.prenom}")
    private String adminPrenom;

    @Override
// Cree le compte administrateur par defaut s'il n'existe pas encore.
    public void run(ApplicationArguments args) {

        if (adminRepository.existsByEmail(adminEmail)) {
            log.info(" Compte admin dÃ©jÃ  initialisÃ© â€” aucune action.");
            return;
        }

        // CrÃ©er l'admin SANS totpSecret
        Admin admin = new Admin(
                adminEmail,
                passwordEncoder.encode(adminPassword),
                adminNom,
                adminPrenom
        );
        // totpSecret reste null intentionnellement

        adminRepository.save(admin);

        log.info("â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•");
        log.info("âœ… Compte admin crÃ©Ã©");
        log.info("   Email    : {}", adminEmail);
        log.info("   Le secret TOTP sera gÃ©nÃ©rÃ© au premier login");
        log.info("â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•â•");
    }
}
