package pharmalink.app.features.staffProfile.service;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.common.exception.UnauthorizedException;
import pharmalink.app.domain.accounts.model.Role;
import pharmalink.app.domain.accounts.model.Utilisateur;
import pharmalink.app.domain.accounts.repository.UtilisateurRepository;
import pharmalink.app.features.auth.validation.PasswordRules;
import pharmalink.app.features.staffProfile.dto.ChangePasswordRequest;
import pharmalink.app.features.staffProfile.dto.staffProfileResponse;
import pharmalink.app.features.staffProfile.dto.UpdateStaffProfileRequest;
import pharmalink.app.features.staffProfile.mapper.StaffProfileMapper;

// Gere la logique metier du profil personnel pour les comptes staff connectes.
@Service
@RequiredArgsConstructor
@Transactional
public class staffProfileServiceImpl implements staffProfileService {

    private final UtilisateurRepository utilisateurRepository;
    private final StaffProfileMapper staffProfileMapper;
    private final PasswordEncoder passwordEncoder;

    // Retourne les informations personnelles du membre du staff connecte.
    @Override
    @Transactional(readOnly = true)
    public staffProfileResponse getCurrentStaffProfile(String email) {
        Utilisateur utilisateur = loadStaffUser(email);
        return staffProfileMapper.toResponse(utilisateur);
    }

    // Met a jour les informations personnelles modifiables du membre du staff connecte.
    @Override
    public staffProfileResponse updateCurrentStaffProfile(String email, UpdateStaffProfileRequest request) {
        Utilisateur utilisateur = loadStaffUser(email);
        staffProfileMapper.updateEntity(utilisateur, request);
        Utilisateur savedUtilisateur = utilisateurRepository.save(utilisateur);
        return staffProfileMapper.toResponse(savedUtilisateur);
    }

    // Change le mot de passe du membre du staff connecte apres verification metier.
    @Override
    public void changePassword(String email, ChangePasswordRequest request) {
        Utilisateur utilisateur = loadStaffUser(email);

        if (!passwordEncoder.matches(request.currentPassword(), utilisateur.getPassword())) {
            throw new BadRequestException("Le mot de passe actuel est incorrect");
        }

        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new BadRequestException("La confirmation du mot de passe ne correspond pas");
        }

        if (passwordEncoder.matches(request.newPassword(), utilisateur.getPassword())) {
            throw new BadRequestException("Le nouveau mot de passe doit etre different du mot de passe actuel");
        }

        if (!request.newPassword().matches(PasswordRules.REGEX)) {
            throw new BadRequestException(PasswordRules.MESSAGE);
        }

        utilisateur.setPassword(passwordEncoder.encode(request.newPassword()));
        utilisateurRepository.save(utilisateur);
    }

    // Charge un utilisateur staff par email et verifie qu il appartient bien au personnel.
    private Utilisateur loadStaffUser(String email) {
        Utilisateur utilisateur = utilisateurRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException("Utilisateur connecte introuvable avec l email : " + email));

        if (utilisateur.getRole() != Role.PHARMACIEN && utilisateur.getRole() != Role.ASSISTANT) {
            throw new UnauthorizedException("Profil staff reserve aux pharmaciens et assistants");
        }

        return utilisateur;
    }
}
