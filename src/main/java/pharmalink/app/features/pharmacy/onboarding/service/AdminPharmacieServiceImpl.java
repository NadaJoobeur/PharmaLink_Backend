package pharmalink.app.features.pharmacy.onboarding.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pharmalink.app.common.exception.BadRequestException;
import pharmalink.app.common.exception.ResourceNotFoundException;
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

// Ce fichier gere les actions admin sur les pharmacies.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AdminPharmacieServiceImpl implements AdminPharmacieService {

    private final PharmacieRepository pharmacieRepository;
    private final PharmacieMapper pharmacieMapper;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    @Value("${app.frontend.activation-url}")
    private String frontendActivationUrl;

    // Retourne les pharmacies triees par date de creation decroissante.
    @Override
    public List<PharmacieResponse> getAllPharmacies() {
        return pharmacieRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Pharmacie::getDateCreation).reversed())
                .map(pharmacieMapper::toResponse)
                .toList();
    }

    // Charge une pharmacie precise et la convertit en reponse exploitable.
    @Override
    public PharmacieResponse getPharmacyById(Long id) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        return pharmacieMapper.toResponse(pharmacie);
    }

    // Charge et securise l'acces a un document justificatif de pharmacie.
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

    // Approuve une pharmacie et envoie le lien d'activation au proprietaire.
    @Override
    @Transactional
    public PharmacieResponse validatePharmacy(Long id) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        if (pharmacie.getStatut() != StatutPharmacie.EN_ATTENTE) {
            throw new RuntimeException("Seules les demandes en attente peuvent etre approuvees");
        }

        pharmacie.setStatut(StatutPharmacie.APPROUVEE);
        pharmacie.setDateEnvoiLienActivation(LocalDateTime.now());
        pharmacie.setMotifRefus(null);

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

    // Refuse une pharmacie en attente et envoie le motif de refus.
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

    // Met a jour le statut admin d une pharmacie deja operationnelle.
    @Override
    @Transactional
    public PharmacieResponse updatePharmacyStatus(Long id, StatutPharmacie statut) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        assertEditableCurrentStatus(pharmacie.getStatut());
        assertEditableTargetStatus(statut);

        pharmacie.setStatut(statut);
        pharmacie.setMotifRefus(null);

        Pharmacie savedPharmacie = pharmacieRepository.save(pharmacie);
        return pharmacieMapper.toResponse(savedPharmacie);
    }

    // Construit le lien frontend contenant le token signe.
    private String buildActivationLink(String token) {
        return frontendActivationUrl + "?token=" +
                URLEncoder.encode(token, StandardCharsets.UTF_8);
    }

    // Choisit le bon chemin de document selon le type demande.
    private String resolveDocumentPath(Pharmacie pharmacie, String type) {
        return switch (type.toLowerCase()) {
            case "cnopt" -> pharmacie.getCheminCnopt();
            case "autorisation" -> pharmacie.getCheminAutorisation();
            default -> throw new ResourceNotFoundException("Type de document invalide : " + type);
        };
    }

    // Detecte le type MIME du document.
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

    // Verifie que le statut actuel peut etre modifie par ce flux admin.
    private void assertEditableCurrentStatus(StatutPharmacie currentStatus) {
        if (currentStatus != StatutPharmacie.ACTIVE && currentStatus != StatutPharmacie.SUSPENDUE) {
            throw new BadRequestException(
                    "Seules les pharmacies actives ou suspendues peuvent etre modifiees depuis cette action"
            );
        }
    }

    // Verifie que le nouveau statut cible reste dans la liste autorisee.
    private void assertEditableTargetStatus(StatutPharmacie targetStatus) {
        if (targetStatus != StatutPharmacie.ACTIVE && targetStatus != StatutPharmacie.SUSPENDUE) {
            throw new BadRequestException(
                    "Le statut cible doit etre ACTIVE ou SUSPENDUE"
            );
        }
    }
}
