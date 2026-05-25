package pharmalink.app.features.adminUsers.service;


import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ConflictException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.comptes.model.Admin;
import pharmalink.app.domain.comptes.model.Assistant;
import pharmalink.app.domain.comptes.model.Patient;
import pharmalink.app.domain.comptes.model.Pharmacien;
import pharmalink.app.domain.comptes.model.Role;
import pharmalink.app.domain.comptes.model.StatutAssistant;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.AdminRepository;
import pharmalink.app.domain.comptes.repository.AssistantRepository;
import pharmalink.app.domain.comptes.repository.PharmacienRepository;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.adminUsers.dto.AdminUserCreationResponse;
import pharmalink.app.features.adminUsers.dto.AdminUserDetailResponse;
import pharmalink.app.features.adminUsers.dto.AdminUserPharmacyOptionResponse;
import pharmalink.app.features.adminUsers.dto.AdminUserPharmacySelectionFlow;
import pharmalink.app.features.adminUsers.dto.AdminUsersListResponse;
import pharmalink.app.features.adminUsers.dto.AdminUsersStatsResponse;
import pharmalink.app.features.adminUsers.dto.CreateManagedAssistantRequest;
import pharmalink.app.features.adminUsers.dto.CreateManagedPharmacienWithNewPharmacyRequest;
import pharmalink.app.features.adminUsers.dto.CreateManagedUserRequest;
import pharmalink.app.features.adminUsers.dto.PasswordMode;
import pharmalink.app.features.adminUsers.dto.UpdateAdminUserRequest;
import pharmalink.app.features.adminUsers.mapper.AdminUsersMapper;
import pharmalink.app.features.auth.dto.MessageResponse;
import pharmalink.app.features.myProfile.service.ProfilePhotoContent;
import pharmalink.app.features.myProfile.service.ProfilePhotoStorageService;
import pharmalink.app.shared.mail.EmailService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;


@Service
@RequiredArgsConstructor
@Transactional
// Porte la logique de lecture et creation de la gestion admin des utilisateurs.
public class AdminUsersServiceImpl implements AdminUsersService {

    private final UtilisateurRepository utilisateurRepository;
    private final AdminRepository adminRepository;
    private final AssistantRepository assistantRepository;
    private final PharmacienRepository pharmacienRepository;
    private final PharmacieRepository pharmacieRepository;
    private final AdminUsersMapper adminUsersMapper;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final ProfilePhotoStorageService profilePhotoStorageService;
    private static final String ADMIN_CREATED_PHARMACY_TEXT_PLACEHOLDER = "A_COMPLETER";
    private static final int ADMIN_CREATED_PHARMACY_CODE_POSTAL_PLACEHOLDER = 0;

    @Override
    @Transactional(readOnly = true)
    // Charge la liste admin filtree et ses statistiques.
    public AdminUsersListResponse getUsers(String currentAdminEmail, String search, Role role, StatutUtilisateur statut) {
        List<Utilisateur> visibleUsers = utilisateurRepository.findAllByEmailNotOrderByDateInscriptionDesc(currentAdminEmail);

        List<Utilisateur> filteredUsers = visibleUsers.stream()
                .filter(user -> matchesSearch(user, search))
                .filter(user -> role == null || user.getRole() == role)
                .filter(user -> statut == null || user.getStatut() == statut)
                .toList();

        return AdminUsersListResponse.builder()
                .users(filteredUsers.stream().map(adminUsersMapper::toSummary).toList())
                .stats(buildStats(visibleUsers))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    // Charge le detail d un utilisateur autre que l admin courant.
    public AdminUserDetailResponse getUserDetail(String currentAdminEmail, Long userId) {
        Utilisateur utilisateur = utilisateurRepository.findByIdAndEmailNot(userId, currentAdminEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable avec l id : " + userId
                ));

        return adminUsersMapper.toDetail(utilisateur, resolveLinkedPharmacien(utilisateur));
    }

    @Override
    @Transactional(readOnly = true)
    // Charge la photo de profil d un utilisateur visible par l administrateur.
    public ProfilePhotoContent getUserPhoto(String currentAdminEmail, Long userId) {
        Utilisateur utilisateur = utilisateurRepository.findByIdAndEmailNot(userId, currentAdminEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable avec l id : " + userId
                ));

        return profilePhotoStorageService.loadProfilePhoto(utilisateur.getPhotoPath());
    }

    // Met a jour un utilisateur gerable par l admin puis retourne son detail.
    @Override
    // Met a jour un utilisateur gerable par l admin puis retourne son detail.
    public AdminUserDetailResponse updateUser(
            String currentAdminEmail,
            Long userId,
            UpdateAdminUserRequest request
    ) {
        Utilisateur utilisateur = utilisateurRepository.findByIdAndEmailNot(userId, currentAdminEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable avec l id : " + userId
                ));

        validateEmailUniqueness(request.getEmail(), utilisateur.getId());
        validateAllowedManualStatus(request.getStatut(), utilisateur);

        applyCommonUpdates(utilisateur, request);
        applyRoleSpecificUpdates(utilisateur, request);

        Utilisateur updatedUtilisateur = utilisateurRepository.save(utilisateur);

        return adminUsersMapper.toDetail(updatedUtilisateur, resolveLinkedPharmacien(updatedUtilisateur));
    }
    
    // Bloque les transitions manuelles vers le statut technique INACTIF.
    private void validateAllowedManualStatus(StatutUtilisateur statut, Utilisateur utilisateur) {
        if (utilisateur.getStatut() == StatutUtilisateur.INACTIF) {
            throw new BadRequestException(
                    "Un utilisateur en attente d activation ne peut pas etre modifie manuellement."
            );
        }

        if (statut == StatutUtilisateur.INACTIF) {
            throw new BadRequestException("Le statut INACTIF est reserve aux flux systeme d activation.");
        }

        if (utilisateur instanceof Assistant assistant) {
            validateAssistantManualStatus(assistant);
        }
    }

    // Interdit de modifier manuellement un assistant encore en attente d activation.
    
    private void validateAssistantManualStatus(Assistant assistant) {
        if (assistant.getEffectiveStatutAssistant() == StatutAssistant.EN_ATTENTE_ACTIVATION) {
            throw new BadRequestException(
                    "Un assistant en attente d activation ne peut pas etre modifie via les statuts admin."
            );
        }
    }

    @Override

    // Supprime definitivement un utilisateur autre que l admin courant.
    public MessageResponse deleteUser(String currentAdminEmail, Long userId) {
        Utilisateur utilisateur = utilisateurRepository.findByIdAndEmailNot(userId, currentAdminEmail)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Utilisateur introuvable avec l id : " + userId
                ));

        try {
            utilisateurRepository.delete(utilisateur);
            utilisateurRepository.flush();
        } catch (DataIntegrityViolationException exception) {
            throw new ConflictException("Suppression impossible car cet utilisateur est encore lie a d autres donnees");
        }

        return new MessageResponse("Utilisateur supprime avec succes");
    }

    @Override
    // Cree un administrateur depuis l espace admin.
    public AdminUserCreationResponse createAdmin(String currentAdminEmail, CreateManagedUserRequest request) {
        ensureAdminExists(currentAdminEmail);

        String normalizedEmail = normalizeEmail(request.getEmail());
        assertEmailAvailable(normalizedEmail);

        String rawPassword = resolveRawPassword(request.getPasswordMode(), request.getPassword());

        Admin admin = new Admin();
        admin.setPrenom(request.getPrenom().trim());
        admin.setNom(request.getNom().trim());
        admin.setEmail(normalizedEmail);
        admin.setTelephone(request.getTelephone().trim());
        admin.setPassword(passwordEncoder.encode(rawPassword));
        admin.setRole(Role.ADMIN);
        admin.setStatut(StatutUtilisateur.ACTIF);
        admin.setCreatedByAdmin(true);

        Admin savedAdmin = adminRepository.save(admin);

        sendCredentialsEmail(savedAdmin.getEmail(), buildFullName(savedAdmin.getPrenom(), savedAdmin.getNom()), rawPassword);

        return buildCreationResponse(
                "Administrateur cree avec succes",
                savedAdmin.getId(),
                savedAdmin.getRole(),
                null,
                null,
                savedAdmin.getCreatedByAdmin(),
                request.getPasswordMode(),
                rawPassword
        );
    }

    @Override
    // Cree un patient depuis l espace admin.
    public AdminUserCreationResponse createPatient(String currentAdminEmail, CreateManagedUserRequest request) {
        ensureAdminExists(currentAdminEmail);

        String normalizedEmail = normalizeEmail(request.getEmail());
        assertEmailAvailable(normalizedEmail);

        String rawPassword = resolveRawPassword(request.getPasswordMode(), request.getPassword());

        Patient patient = new Patient();
        patient.setPrenom(request.getPrenom().trim());
        patient.setNom(request.getNom().trim());
        patient.setEmail(normalizedEmail);
        patient.setTelephone(request.getTelephone().trim());
        patient.setPassword(passwordEncoder.encode(rawPassword));
        patient.setRole(Role.PATIENT);
        patient.setStatut(StatutUtilisateur.ACTIF);
        patient.setCreatedByAdmin(true);
        patient.setLatitude(null);
        patient.setLongitude(null);

        Patient savedPatient = (Patient) utilisateurRepository.save(patient);

        sendCredentialsEmail(
                savedPatient.getEmail(),
                buildFullName(savedPatient.getPrenom(), savedPatient.getNom()),
                rawPassword
        );

        return buildCreationResponse(
                "Patient cree avec succes",
                savedPatient.getId(),
                savedPatient.getRole(),
                null,
                null,
                savedPatient.getCreatedByAdmin(),
                request.getPasswordMode(),
                rawPassword
        );
    }


    @Override
    // Cree un assistant actif rattache a une pharmacie existante.
    public AdminUserCreationResponse createAssistant(String currentAdminEmail, CreateManagedAssistantRequest request) {
        ensureAdminExists(currentAdminEmail);

        Pharmacie pharmacie = pharmacieRepository.findById(request.getPharmacieId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pharmacie introuvable avec l id : " + request.getPharmacieId()
                ));

        assertAssistantEligiblePharmacy(pharmacie);

        String normalizedEmail = normalizeEmail(request.getEmail());
        assertEmailAvailable(normalizedEmail);

        String rawPassword = resolveRawPassword(request.getPasswordMode(), request.getPassword());

        Assistant assistant = new Assistant();
        assistant.setPrenom(request.getPrenom().trim());
        assistant.setNom(request.getNom().trim());
        assistant.setEmail(normalizedEmail);
        assistant.setTelephone(request.getTelephone().trim());
        assistant.setPassword(passwordEncoder.encode(rawPassword));
        assistant.setRole(Role.ASSISTANT);
        assistant.setStatut(StatutUtilisateur.ACTIF);
        assistant.setCreatedByAdmin(true);
        assistant.setPharmacie(pharmacie);
        assistant.setPermissions(request.getPermissions());
        assistant.setStatutAssistant(StatutAssistant.ACTIVE);
        assistant.setDateActivation(LocalDateTime.now());
        assistant.setDateDernierEnvoiInvitation(null);

        Assistant savedAssistant = assistantRepository.save(assistant);

        sendCredentialsEmail(
                savedAssistant.getEmail(),
                buildFullName(savedAssistant.getPrenom(), savedAssistant.getNom()),
                rawPassword
        );

        return buildCreationResponse(
                "Assistant cree avec succes",
                savedAssistant.getId(),
                savedAssistant.getRole(),
                pharmacie.getId(),
                null,
                savedAssistant.getCreatedByAdmin(),
                request.getPasswordMode(),
                rawPassword
        );
    }
   
    @Override
    @Transactional(readOnly = true)
    // Retourne les pharmacies eligibles pour un flux de creation admin.
    public List<AdminUserPharmacyOptionResponse> getEligiblePharmacies(
            String currentAdminEmail,
            AdminUserPharmacySelectionFlow flow
    ) {
        ensureAdminExists(currentAdminEmail);

        List<Pharmacie> pharmacies = pharmacieRepository.findByStatutInOrderByNomAsc(
                resolveEligibleStatuses(flow)
        );

        if (flow == AdminUserPharmacySelectionFlow.ASSISTANT) {
            pharmacies = pharmacies.stream()
                    .filter(this::isAssistantEligiblePharmacy)
                    .toList();
        }

        return pharmacies.stream()
                .map(pharmacie -> adminUsersMapper.toPharmacyOption(
                        pharmacie,
                        pharmacienRepository
                                .findFirstByPharmacieIdAndStatut(pharmacie.getId(), StatutUtilisateur.ACTIF)
                                .orElse(null)
                ))
                .toList();
    }

    @Override
    // Cree une nouvelle pharmacie admin-validee avec son pharmacien principal actif.
    public AdminUserCreationResponse createPharmacienWithNewPharmacy(
            String currentAdminEmail,
            CreateManagedPharmacienWithNewPharmacyRequest request
    ) {
        ensureAdminExists(currentAdminEmail);

        String normalizedEmail = normalizeEmail(request.getEmail());
        assertEmailAvailable(normalizedEmail);

        if (pharmacieRepository.existsByOwnerEmail(normalizedEmail)) {
            throw new ConflictException("Une pharmacie existe deja avec cet email proprietaire");
        }

        String rawPassword = resolveRawPassword(request.getPasswordMode(), request.getPassword());

        Pharmacie pharmacie = buildAdminCreatedPharmacy(request, normalizedEmail);
        Pharmacie savedPharmacie = pharmacieRepository.save(pharmacie);

        Pharmacien pharmacien = new Pharmacien();
        pharmacien.setPrenom(request.getPrenom().trim());
        pharmacien.setNom(request.getNom().trim());
        pharmacien.setEmail(normalizedEmail);
        pharmacien.setTelephone(request.getTelephone().trim());
        pharmacien.setPassword(passwordEncoder.encode(rawPassword));
        pharmacien.setRole(Role.PHARMACIEN);
        pharmacien.setStatut(StatutUtilisateur.ACTIF);
        pharmacien.setCreatedByAdmin(true);
        pharmacien.setPasswordChangeRequired(Boolean.TRUE);
        pharmacien.setPharmacie(savedPharmacie);

        Pharmacien savedPharmacien = pharmacienRepository.save(pharmacien);

        sendCredentialsEmail(
                savedPharmacien.getEmail(),
                buildFullName(savedPharmacien.getPrenom(), savedPharmacien.getNom()),
                rawPassword
        );

        return buildCreationResponse(
                "Pharmacie et pharmacien crees avec succes",
                savedPharmacien.getId(),
                savedPharmacien.getRole(),
                savedPharmacie.getId(),
                null,
                savedPharmacien.getCreatedByAdmin(),
                request.getPasswordMode(),
                rawPassword
        );
    }

    @Override
    // Affecte un nouveau pharmacien actif principal a une pharmacie existante.
    public AdminUserCreationResponse createPharmacienForExistingPharmacy(
            String currentAdminEmail,
            Long pharmacieId,
            CreateManagedUserRequest request
    ) {
        ensureAdminExists(currentAdminEmail);

        Pharmacie pharmacie = pharmacieRepository.findById(pharmacieId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Pharmacie introuvable avec l id : " + pharmacieId
                ));

        if (pharmacie.getStatut() != StatutPharmacie.ACTIVE) {
            throw new BadRequestException("Un pharmacien ne peut etre affecte qu a une pharmacie active");
}


        String normalizedEmail = normalizeEmail(request.getEmail());
        assertEmailAvailable(normalizedEmail);

        String rawPassword = resolveRawPassword(request.getPasswordMode(), request.getPassword());

        Pharmacien currentActivePharmacien = pharmacienRepository
                .findFirstByPharmacieIdAndStatut(pharmacieId, StatutUtilisateur.ACTIF)
                .orElse(null);

        Long replacedUserId = null;

        if (currentActivePharmacien != null) {
            currentActivePharmacien.setStatut(StatutUtilisateur.SUSPENDED);
            currentActivePharmacien.setSuspendedByPharmacy(Boolean.FALSE);
            currentActivePharmacien.setStatutAvantSuspensionPharmacie(null);
            pharmacienRepository.save(currentActivePharmacien);
            replacedUserId = currentActivePharmacien.getId();
        }

        Pharmacien pharmacien = new Pharmacien();
        pharmacien.setPrenom(request.getPrenom().trim());
        pharmacien.setNom(request.getNom().trim());
        pharmacien.setEmail(normalizedEmail);
        pharmacien.setTelephone(request.getTelephone().trim());
        pharmacien.setPassword(passwordEncoder.encode(rawPassword));
        pharmacien.setRole(Role.PHARMACIEN);
        pharmacien.setStatut(StatutUtilisateur.ACTIF);
        pharmacien.setCreatedByAdmin(true);
        pharmacien.setPasswordChangeRequired(Boolean.TRUE);
        pharmacien.setPharmacie(pharmacie);

        Pharmacien savedPharmacien = pharmacienRepository.save(pharmacien);

        sendCredentialsEmail(
                savedPharmacien.getEmail(),
                buildFullName(savedPharmacien.getPrenom(), savedPharmacien.getNom()),
                rawPassword
        );

        return buildCreationResponse(
                "Pharmacien affecte avec succes",
                savedPharmacien.getId(),
                savedPharmacien.getRole(),
                pharmacie.getId(),
                replacedUserId,
                savedPharmacien.getCreatedByAdmin(),
                request.getPasswordMode(),
                rawPassword
        );
    }

    // Construit les compteurs globaux affiches sur la page admin.
    private AdminUsersStatsResponse buildStats(List<Utilisateur> users) {
        return AdminUsersStatsResponse.builder()
                .total(users.size())
                .admins(countByRole(users, Role.ADMIN))
                .patients(countByRole(users, Role.PATIENT))
                .pharmaciens(countByRole(users, Role.PHARMACIEN))
                .assistants(countByRole(users, Role.ASSISTANT))
                .actifs(countByStatut(users, StatutUtilisateur.ACTIF))
                .inactifs(countByStatut(users, StatutUtilisateur.INACTIF))
                .suspended(countByStatut(users, StatutUtilisateur.SUSPENDED))
                .build();
    }

    // Retourne vrai si l utilisateur correspond a la recherche libre.
    private boolean matchesSearch(Utilisateur utilisateur, String search) {
        if (search == null || search.isBlank()) {
            return true;
        }

        String normalizedSearch = normalizeSearchTerm(search);

        return String.valueOf(utilisateur.getId()).contains(normalizedSearch)
                || containsNormalized(utilisateur.getNom(), normalizedSearch)
                || containsNormalized(utilisateur.getPrenom(), normalizedSearch)
                || containsNormalized(utilisateur.getEmail(), normalizedSearch)
                || containsNormalized(buildFullName(utilisateur.getPrenom(), utilisateur.getNom()), normalizedSearch)
                || containsNormalized(buildFullName(utilisateur.getNom(), utilisateur.getPrenom()), normalizedSearch);
    }
    // Verifie si une valeur textuelle normalisee contient la recherche.
    private boolean containsNormalized(String value, String normalizedSearch) {
        if (value == null || value.isBlank()) {
            return false;
        }

        return normalizeSearchTerm(value).contains(normalizedSearch);
    }

    // Uniformise les espaces et la casse pour la recherche utilisateur.
    private String normalizeSearchTerm(String value) {
        return value == null
                ? ""
                : value.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }

    // Compte les utilisateurs correspondant au role donne.
    private long countByRole(List<Utilisateur> users, Role role) {
        return users.stream().filter(user -> user.getRole() == role).count();
    }

    // Compte les utilisateurs correspondant au statut donne.
    private long countByStatut(List<Utilisateur> users, StatutUtilisateur statut) {
        return users.stream().filter(user -> user.getStatut() == statut).count();
    }

    // Retourne le pharmacien actif principal lie si l utilisateur detaille est un assistant.
    private Pharmacien resolveLinkedPharmacien(Utilisateur utilisateur) {
        if (utilisateur instanceof Pharmacien pharmacien) {
            return pharmacien;
        }

        if (utilisateur instanceof Assistant assistant
                && assistant.getPharmacie() != null
                && assistant.getPharmacie().getId() != null) {
            return pharmacienRepository
                    .findFirstByPharmacieIdAndStatut(assistant.getPharmacie().getId(), StatutUtilisateur.ACTIF)
                    .orElse(null);
        }

        return null;
    }

    // Verifie qu aucun autre utilisateur ne porte deja cet email.
    private void validateEmailUniqueness(String email, Long currentUserId) {
        if (utilisateurRepository.existsByEmailAndIdNot(email, currentUserId)) {
            throw new ConflictException("Un autre utilisateur existe deja avec cet email");
        }
    }

    // Applique les champs communs modifiables a tous les utilisateurs.
    private void applyCommonUpdates(Utilisateur utilisateur, UpdateAdminUserRequest request) {
        utilisateur.setPrenom(request.getPrenom().trim());
        utilisateur.setNom(request.getNom().trim());
        utilisateur.setEmail(request.getEmail().trim());
        utilisateur.setTelephone(normalizeNullable(request.getTelephone()));
        utilisateur.setStatut(request.getStatut());
        utilisateur.setSuspendedByPharmacy(Boolean.FALSE);
        utilisateur.setStatutAvantSuspensionPharmacie(null);
    }


    // Applique les champs metier specifiques selon le role de l utilisateur.
    private void applyRoleSpecificUpdates(Utilisateur utilisateur, UpdateAdminUserRequest request) {
        if (utilisateur instanceof Patient patient) {
            applyPatientUpdates(patient, request);
            return;
        }

        if (utilisateur instanceof Assistant assistant) {
            assistant.refreshInvitationData(
                    assistant.getNom(),
                    assistant.getPrenom(),
                    assistant.getTelephone(),
                    request.getPermissions()
            );
        }
    }

    // Applique les coordonnees obligatoires pour un patient.
    private void applyPatientUpdates(Patient patient, UpdateAdminUserRequest request) {
        if (request.getLatitude() == null || request.getLongitude() == null) {
            throw new BadRequestException("Latitude et longitude sont obligatoires pour un patient");
        }

        patient.setLatitude(request.getLatitude());
        patient.setLongitude(request.getLongitude());
    }

    // Verifie que l administrateur initiateur existe toujours.
    private void ensureAdminExists(String currentAdminEmail) {
        adminRepository.findByEmail(normalizeEmail(currentAdminEmail))
                .orElseThrow(() -> new ResourceNotFoundException("Administrateur introuvable"));
    }

    // Verifie que l email ne collide avec aucun compte existant.
    private void assertEmailAvailable(String email) {
        if (utilisateurRepository.existsByEmail(email)) {
            throw new ConflictException("Un utilisateur existe deja avec cet email");
        }
    }
    // Construit une pharmacie admin-creee avec les valeurs minimales imposees par la base.
    private Pharmacie buildAdminCreatedPharmacy(
            CreateManagedPharmacienWithNewPharmacyRequest request,
            String normalizedEmail
    ) {
        Pharmacie pharmacie = new Pharmacie();
        pharmacie.setNom(request.getPharmacyName().trim());
        pharmacie.setTelephone(null);
        pharmacie.setHoraires(null);
        pharmacie.setNumeroBatiment(ADMIN_CREATED_PHARMACY_TEXT_PLACEHOLDER);
        pharmacie.setRue(null);
        pharmacie.setVille(null);
        pharmacie.setCodePostal(ADMIN_CREATED_PHARMACY_CODE_POSTAL_PLACEHOLDER);
        pharmacie.setPays(null);
        pharmacie.setLatitude(null);
        pharmacie.setLongitude(null);
        pharmacie.setOwnerNom(request.getNom().trim());
        pharmacie.setOwnerPrenom(request.getPrenom().trim());
        pharmacie.setOwnerEmail(normalizedEmail);
        pharmacie.setOwnerTelephone(request.getTelephone().trim());
        pharmacie.setCheminCnopt(null);
        pharmacie.setCheminAutorisation(null);
        pharmacie.setStatut(StatutPharmacie.ACTIVE);
        pharmacie.setDateEnvoiLienActivation(null);
        pharmacie.setMotifRefus(null);
        return pharmacie;
    }

    // Verifie qu une pharmacie peut réellement recevoir un assistant.
    private void assertAssistantEligiblePharmacy(Pharmacie pharmacie) {
        if (!isAssistantEligiblePharmacy(pharmacie)) {
            throw new BadRequestException(
                    "Un assistant ne peut etre cree que pour une pharmacie active avec profil complet"
            );
        }
    }

    private boolean isAssistantEligiblePharmacy(Pharmacie pharmacie) {
        return pharmacie.getStatut() == StatutPharmacie.ACTIVE
                && hasCompletedPharmacyProfile(pharmacie)
                && hasCompletedPharmacyDocuments(pharmacie);
    }

    private boolean hasCompletedPharmacyProfile(Pharmacie pharmacie) {
        return !isBlank(pharmacie.getTelephone())
                && !isBlank(pharmacie.getHoraires())
                && !isPlaceholder(pharmacie.getNumeroBatiment())
                && !isBlank(pharmacie.getRue())
                && !isBlank(pharmacie.getVille())
                && pharmacie.getCodePostal() != null
                && pharmacie.getCodePostal() > 0
                && !isBlank(pharmacie.getPays())
                && pharmacie.getLatitude() != null
                && pharmacie.getLongitude() != null;
    }

    private boolean hasCompletedPharmacyDocuments(Pharmacie pharmacie) {
        return !isBlank(pharmacie.getCheminCnopt())
                && !isBlank(pharmacie.getCheminAutorisation());
    }

    private boolean isPlaceholder(String value) {
        if (isBlank(value)) {
            return true;
        }

        return ADMIN_CREATED_PHARMACY_TEXT_PLACEHOLDER.equalsIgnoreCase(value.trim());
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    // Resolve le mot de passe brut selon le mode demande.
    private String resolveRawPassword(PasswordMode mode, String password) {
        if (mode == PasswordMode.GENERATED) {
            return generatePassword();
        }

        if (password == null || password.isBlank()) {
            throw new BadRequestException("Le mot de passe est obligatoire en mode manuel");
        }

        return password.trim();
    }

    // Genere un mot de passe lisible et compatible avec les regles existantes.
    private String generatePassword() {
        return "Adm" + System.currentTimeMillis() + "@a1";
    }

    // Envoie les credentials au compte cree par admin.
    private void sendCredentialsEmail(String toEmail, String fullName, String rawPassword) {
        emailService.sendAdminCreatedAccountEmail(toEmail, fullName, rawPassword);
    }

    // Construit la reponse standard de creation admin-driven.
    private AdminUserCreationResponse buildCreationResponse(
            String message,
            Long userId,
            Role role,
            Long pharmacieId,
            Long replacedUserId,
            Boolean createdByAdmin,
            PasswordMode passwordMode,
            String rawPassword
    ) {
        return AdminUserCreationResponse.builder()
                .message(message)
                .userId(userId)
                .role(role.name())
                .pharmacieId(pharmacieId)
                .replacedUserId(replacedUserId)
                .createdByAdmin(createdByAdmin)
                .generatedPassword(passwordMode == PasswordMode.GENERATED ? rawPassword : null)
                .emailSent(true)
                .build();
    }

    // Normalise un email avant validation ou persistence.
    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    // Normalise une chaine nullable avant persistence.
    private String normalizeNullable(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }

        return value.trim();
    }

    // Assemble un nom complet lisible pour les emails.
    private String buildFullName(String prenom, String nom) {
        return (prenom.trim() + " " + nom.trim()).trim();
    }
    // Retourne les statuts de pharmacie autorises selon le flux de creation.
    private List<StatutPharmacie> resolveEligibleStatuses(AdminUserPharmacySelectionFlow flow) {
    return switch (flow) {
        case ASSISTANT -> List.of(StatutPharmacie.ACTIVE);
        case PHARMACIEN_EXISTING -> List.of(StatutPharmacie.ACTIVE);
    };
}
}
