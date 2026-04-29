package pharmalink.app.features.pharmacy.onboarding.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.domain.comptes.model.Pharmacien;
import pharmalink.app.domain.comptes.model.StatutUtilisateur;
import pharmalink.app.domain.comptes.model.Utilisateur;
import pharmalink.app.domain.comptes.repository.AssistantRepository;
import pharmalink.app.domain.comptes.repository.PharmacienRepository;
import pharmalink.app.domain.comptes.repository.UtilisateurRepository;
import pharmalink.app.domain.pharmacies.mapper.PharmacieMapper;
import pharmalink.app.domain.pharmacies.model.Pharmacie;
import pharmalink.app.domain.pharmacies.model.StatutPharmacie;
import pharmalink.app.domain.pharmacies.repository.PharmacieRepository;
import pharmalink.app.features.pharmacy.onboarding.dto.PharmacieResponse;
import pharmalink.app.shared.jwt.JwtUtil;
import pharmalink.app.shared.mail.EmailService;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

// Ce fichier gere les actions admin sur les pharmacies.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminPharmacieServiceImpl implements AdminPharmacieService {

    private final PharmacieRepository pharmacieRepository;
    private final PharmacieMapper pharmacieMapper;
    private final PharmacienRepository pharmacienRepository;
    private final AssistantRepository assistantRepository;
    private final UtilisateurRepository utilisateurRepository;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    @Value("${app.frontend.activation-url}")
    private String frontendActivationUrl;

    @Override
    public List<PharmacieResponse> getAllPharmacies() {
        return pharmacieRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Pharmacie::getDateCreation).reversed())
                .map(pharmacieMapper::toResponse)
                .toList();
    }

    @Override
    public PharmacieResponse getPharmacyById(Long id) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        return pharmacieMapper.toResponse(pharmacie);
    }

    @Override
    public PharmacieDocumentContent getPharmacyDocument(Long id, String type) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        String relativePath = resolveDocumentPath(pharmacie, type);
        Path storageRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        Path documentPath = storageRoot.resolve(relativePath).normalize();

        if (!documentPath.startsWith(storageRoot) || Files.notExists(documentPath) || !Files.isRegularFile(documentPath)) {
            throw new ResourceNotFoundException("Document introuvable pour la pharmacie avec l'id : " + id);
        }

        MediaType mediaType = detectMediaType(documentPath);
        Resource resource = new PathResource(documentPath);

        return new PharmacieDocumentContent(resource, mediaType, documentPath.getFileName().toString());
    }

    @Override
    @Transactional
    // Approuve une pharmacie, cree le pharmacien en attente et envoie le lien d'activation.
    public PharmacieResponse validatePharmacy(Long id) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        if (pharmacie.getStatut() != StatutPharmacie.EN_ATTENTE) {
            throw new RuntimeException("Seules les demandes en attente peuvent etre approuvees");
        }

        String normalizedOwnerEmail = normalizeEmail(pharmacie.getOwnerEmail());
        pharmacie.setOwnerEmail(normalizedOwnerEmail);

        Pharmacien existingPharmacien = pharmacienRepository.findByPharmacieId(pharmacie.getId()).orElse(null);

        if (existingPharmacien == null) {
            if (utilisateurRepository.findByEmailIgnoreCase(normalizedOwnerEmail).isPresent()) {
                throw new BadRequestException("Un utilisateur existe deja avec cet email proprietaire");
            }
        } else if (!existingPharmacien.getEmail().equalsIgnoreCase(normalizedOwnerEmail)) {
            throw new BadRequestException("Un compte pharmacien existe deja pour cette pharmacie avec un autre email");
        }

        pharmacie.setStatut(StatutPharmacie.APPROUVEE);
        pharmacie.setDateEnvoiLienActivation(LocalDateTime.now());
        pharmacie.setMotifRefus(null);

        if (existingPharmacien == null) {
            createPendingPharmacien(pharmacie, normalizedOwnerEmail);
        }

        String activationToken = jwtUtil.generatePharmacyActivationToken(
                pharmacie.getId(),
                pharmacie.getOwnerEmail()
        );

        String activationLink = buildActivationLink(activationToken);

        emailService.sendPharmacyActivationEmail(
                pharmacie.getOwnerEmail(),
                pharmacie.getOwnerPrenom() + " " + pharmacie.getOwnerNom(),
                pharmacie.getNom(),
                activationLink
        );

        Pharmacie savedPharmacie = pharmacieRepository.save(pharmacie);
        return pharmacieMapper.toResponse(savedPharmacie);
    }

    @Override
    @Transactional
    public PharmacieResponse rejectPharmacy(Long id, String motif) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        if (pharmacie.getStatut() != StatutPharmacie.EN_ATTENTE) {
            throw new RuntimeException("Seules les demandes en attente peuvent etre refusees");
        }

        pharmacie.setStatut(StatutPharmacie.REFUSEE);
        pharmacie.setMotifRefus(motif);

        emailService.sendPharmacyRejectionEmail(
                pharmacie.getOwnerEmail(),
                pharmacie.getOwnerPrenom() + " " + pharmacie.getOwnerNom(),
                pharmacie.getNom(),
                motif
        );

        Pharmacie savedPharmacie = pharmacieRepository.save(pharmacie);
        return pharmacieMapper.toResponse(savedPharmacie);
    }

    @Override
    @Transactional
    public PharmacieResponse updatePharmacyStatus(Long id, StatutPharmacie statut) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        StatutPharmacie currentStatus = pharmacie.getStatut();

        assertEditableCurrentStatus(currentStatus);
        assertEditableTargetStatus(statut);

        pharmacie.setStatut(statut);
        pharmacie.setMotifRefus(null);

        if (currentStatus != statut) {
            if (statut == StatutPharmacie.SUSPENDUE) {
                suspendLinkedAccounts(pharmacie.getId());
            } else if (currentStatus == StatutPharmacie.SUSPENDUE && statut == StatutPharmacie.ACTIVE) {
                reactivateAccountsSuspendedByPharmacy(pharmacie.getId());
            }
        }

        Pharmacie savedPharmacie = pharmacieRepository.save(pharmacie);
        return pharmacieMapper.toResponse(savedPharmacie);
    }

    private void createPendingPharmacien(Pharmacie pharmacie, String ownerEmail) {
        Pharmacien pharmacien = new Pharmacien();
        pharmacien.setPrenom(pharmacie.getOwnerPrenom());
        pharmacien.setNom(pharmacie.getOwnerNom());
        pharmacien.setEmail(ownerEmail);
        pharmacien.setTelephone(pharmacie.getOwnerTelephone());
        pharmacien.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        pharmacien.setRole(pharmalink.app.domain.comptes.model.Role.PHARMACIEN);
        pharmacien.setStatut(StatutUtilisateur.INACTIF);
        pharmacien.setCreatedByAdmin(false);
        pharmacien.setPharmacie(pharmacie);
        pharmacien.setSuspendedByPharmacy(Boolean.FALSE);
        pharmacien.setStatutAvantSuspensionPharmacie(null);

        pharmacienRepository.save(pharmacien);
    }

    private String normalizeEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }

    // Suspend tous les comptes lies a la pharmacie.
    private void suspendLinkedAccounts(Long pharmacieId) {
        pharmacienRepository.findAllByPharmacieId(pharmacieId)
                .forEach(this::suspendBecausePharmacy);

        assistantRepository.findAllByPharmacieIdOrderByDateInscriptionDesc(pharmacieId)
                .forEach(this::suspendBecausePharmacy);
    }

    // Reactive seulement les comptes suspendus a cause de la pharmacie.
    private void reactivateAccountsSuspendedByPharmacy(Long pharmacieId) {
        pharmacienRepository.findAllByPharmacieId(pharmacieId)
                .forEach(this::restoreAfterPharmacyReactivation);

        assistantRepository.findAllByPharmacieIdOrderByDateInscriptionDesc(pharmacieId)
                .forEach(this::restoreAfterPharmacyReactivation);
    }

    // Marque la suspension comme provenant de la pharmacie.
    private void suspendBecausePharmacy(Utilisateur utilisateur) {
        if (utilisateur.getStatut() == StatutUtilisateur.SUSPENDED) {
            return;
        }

        utilisateur.setStatutAvantSuspensionPharmacie(utilisateur.getStatut());
        utilisateur.setStatut(StatutUtilisateur.SUSPENDED);
        utilisateur.setSuspendedByPharmacy(Boolean.TRUE);
    }

    // Restaure uniquement les comptes suspendus par la pharmacie.
    private void restoreAfterPharmacyReactivation(Utilisateur utilisateur) {
        if (utilisateur.getStatut() != StatutUtilisateur.SUSPENDED
                || !Boolean.TRUE.equals(utilisateur.getSuspendedByPharmacy())) {
            return;
        }

        StatutUtilisateur previousStatus = utilisateur.getStatutAvantSuspensionPharmacie();
        utilisateur.setStatut(previousStatus == null ? StatutUtilisateur.ACTIF : previousStatus);
        utilisateur.setSuspendedByPharmacy(Boolean.FALSE);
        utilisateur.setStatutAvantSuspensionPharmacie(null);
    }

    private String buildActivationLink(String token) {
        return frontendActivationUrl + "?token=" +
                URLEncoder.encode(token, StandardCharsets.UTF_8);
    }

    private String resolveDocumentPath(Pharmacie pharmacie, String type) {
        return switch (type.toLowerCase()) {
            case "cnopt" -> pharmacie.getCheminCnopt();
            case "autorisation" -> pharmacie.getCheminAutorisation();
            default -> throw new ResourceNotFoundException("Type de document invalide : " + type);
        };
    }

    private MediaType detectMediaType(Path documentPath) {
        try {
            String contentType = Files.probeContentType(documentPath);
            if (contentType != null && !contentType.isBlank()) {
                return MediaType.parseMediaType(contentType);
            }
        } catch (Exception ignored) {
        }

        String fileName = documentPath.getFileName().toString().toLowerCase();

        if (fileName.endsWith(".pdf")) {
            return MediaType.APPLICATION_PDF;
        }
        if (fileName.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (fileName.endsWith(".jpg") || fileName.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        }

        return MediaType.APPLICATION_OCTET_STREAM;
    }

    private void assertEditableCurrentStatus(StatutPharmacie currentStatus) {
        if (currentStatus != StatutPharmacie.ACTIVE && currentStatus != StatutPharmacie.SUSPENDUE) {
            throw new BadRequestException(
                    "Seules les pharmacies actives ou suspendues peuvent etre modifiees depuis cette action"
            );
        }
    }

    private void assertEditableTargetStatus(StatutPharmacie targetStatus) {
        if (targetStatus != StatutPharmacie.ACTIVE && targetStatus != StatutPharmacie.SUSPENDUE) {
            throw new BadRequestException(
                    "Le statut cible doit etre ACTIVE ou SUSPENDUE"
            );
        }
    }
}
