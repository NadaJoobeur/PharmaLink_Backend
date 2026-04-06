package pharmalink.app.modules.admin.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import pharmalink.app.modules.admin.model.Admin;
import pharmalink.app.modules.admin.repo.AdminRepository;
import pharmalink.app.shared.util.TotpUtil;

@Slf4j
@Component
@RequiredArgsConstructor
public class DataInitializer implements ApplicationRunner {

    private final AdminRepository adminRepository;
    private final PasswordEncoder passwordEncoder;
    private final TotpUtil totpUtil;

    @Value("${admin.email}")
    private String adminEmail;

    @Value("${admin.password}")
    private String adminPassword;

    @Value("${admin.nom}")
    private String adminNom;

    @Value("${admin.prenom}")
    private String adminPrenom;

    @Override
    public void run(ApplicationArguments args) {

        if (adminRepository.existsByEmail(adminEmail)) {
            log.info(" Compte admin déjà initialisé — aucune action.");
            return;
        }

        // Créer l'admin SANS totpSecret
        Admin admin = new Admin(
                adminEmail,
                passwordEncoder.encode(adminPassword),
                adminNom,
                adminPrenom
        );
        // totpSecret reste null intentionnellement

        adminRepository.save(admin);

        log.info("═══════════════════════════════════════════════");
        log.info("✅ Compte admin créé");
        log.info("   Email    : {}", adminEmail);
        log.info("   Le secret TOTP sera généré au premier login");
        log.info("═══════════════════════════════════════════════");
    }
}
