package pharmalink.app.features.systemRules.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ConflictException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.accounts.repository.AdminRepository;
import pharmalink.app.domain.systemRules.model.RegleSysteme;
import pharmalink.app.domain.systemRules.repository.RegleSystemeRepository;
import pharmalink.app.features.systemRules.dto.SystemRulesRequest;
import pharmalink.app.features.systemRules.dto.SystemRulesResponse;
import pharmalink.app.features.systemRules.mapper.SystemRulesMapper;

import java.util.Locale;

// Porte la logique de creation et de mise a jour des regles systeme.
@Service
@RequiredArgsConstructor
@Transactional
public class SystemRulesServiceImpl implements SystemRulesService {

    private final RegleSystemeRepository regleSystemeRepository;
    private final AdminRepository adminRepository;
    private final SystemRulesMapper systemRulesMapper;

    @Override
    @Transactional(readOnly = true)
    // Charge la configuration systeme courante.
    public SystemRulesResponse getCurrentRules(String currentAdminEmail) {
        ensureAdminExists(currentAdminEmail);

        RegleSysteme regleSysteme = regleSystemeRepository.findTopByOrderByDateMiseAJourDesc()
                .orElseThrow(() -> new ResourceNotFoundException("Aucune regle systeme n est encore configuree"));

        return systemRulesMapper.toResponse(regleSysteme);
    }

    @Override
    // Cree la premiere configuration systeme disponible.
    public SystemRulesResponse createRules(String currentAdminEmail, SystemRulesRequest request) {
        ensureAdminExists(currentAdminEmail);
        validateRules(request);

        if (regleSystemeRepository.findTopByOrderByDateMiseAJourDesc().isPresent()) {
            throw new ConflictException("Une regle systeme existe deja et doit etre mise a jour");
        }

        RegleSysteme regleSysteme = new RegleSysteme();
        systemRulesMapper.updateEntityFromRequest(request, regleSysteme);

        return systemRulesMapper.toResponse(regleSystemeRepository.save(regleSysteme));
    }

    @Override
    // Met a jour une configuration systeme existante par son identifiant.
    public SystemRulesResponse updateRules(String currentAdminEmail, Long rulesId, SystemRulesRequest request) {
        ensureAdminExists(currentAdminEmail);
        validateRules(request);

        RegleSysteme regleSysteme = regleSystemeRepository.findById(rulesId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Regle systeme introuvable avec l id : " + rulesId
                ));

        systemRulesMapper.updateEntityFromRequest(request, regleSysteme);

        return systemRulesMapper.toResponse(regleSystemeRepository.save(regleSysteme));
    }

    // Verifie que l administrateur initiateur existe toujours.
    private void ensureAdminExists(String currentAdminEmail) {
        adminRepository.findByEmail(normalizeEmail(currentAdminEmail))
                .orElseThrow(() -> new ResourceNotFoundException("Administrateur introuvable"));
    }

    // Controle la coherence metier des regles.
    private void validateRules(SystemRulesRequest request) {
        if (request.minRayonKm() > request.maxRayonKm()) {
            throw new BadRequestException("Le rayon minimal ne peut pas depasser le rayon maximal");
        }
    }

    // Normalise un email avant verification.
    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
