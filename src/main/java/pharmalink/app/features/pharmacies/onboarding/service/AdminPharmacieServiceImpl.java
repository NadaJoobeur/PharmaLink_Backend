package pharmalink.app.features.pharmacies.onboarding.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import pharmalink.app.common.exception.ResourceNotFoundException;
import pharmalink.app.features.pharmacies.mapper.PharmacieMapper;
import pharmalink.app.features.pharmacies.model.Pharmacie;
import pharmalink.app.features.pharmacies.model.StatutPharmacie;
import pharmalink.app.features.pharmacies.onboarding.dto.PharmacieResponse;
import pharmalink.app.features.pharmacies.repository.PharmacieRepository;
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

// Ce fichier gÃ¨re les actions admin sur les pharmacies.
// Il centralise la consultation, l'approbation, le refus et l'envoi du lien d'activation.
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
// Implemente les actions admin qui pilotent le workflow d'onboarding pharmacie.
public class AdminPharmacieServiceImpl implements AdminPharmacieService {

    private final PharmacieRepository pharmacieRepository;
    private final PharmacieMapper pharmacieMapper;
    private final JwtUtil jwtUtil;
    private final EmailService emailService;

    @Value("${app.upload.dir:storage}")
    private String uploadDir;

    @Value("${app.frontend.activation-url}")
    private String frontendActivationUrl;

    // Cette mÃ©thode retourne toutes les pharmacies triÃ©es par date dÃ©croissante.
    // Elle alimente la liste admin et ses filtres par statut.
    @Override
// Retourne les pharmacies triees par date de creation decroissante.
    public List<PharmacieResponse> getAllPharmacies() {
        return pharmacieRepository.findAll()
                .stream()
                .sorted(Comparator.comparing(Pharmacie::getDateCreation).reversed())
                .map(pharmacieMapper::toResponse)
                .toList();
    }

    // Cette mÃ©thode retourne une pharmacie prÃ©cise.
    // Elle est utilisÃ©e pour afficher le dÃ©tail dans le modal admin.
    @Override
// Charge une pharmacie precise et la convertit en reponse exploitable.
    public PharmacieResponse getPharmacyById(Long id) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        return pharmacieMapper.toResponse(pharmacie);
    }

    // Cette mÃ©thode retourne un document justificatif de la pharmacie.
    // Elle sÃ©curise le chemin avant de servir le fichier.
    @Override
// Charge et securise l'acces a un document justificatif de pharmacie.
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

    // Cette mÃ©thode approuve une pharmacie en attente et envoie le lien d'activation.
    // Elle enregistre aussi la date d'envoi pour pouvoir calculer l'expiration de l'invitation.
    @Override
    @Transactional
// Approuve une pharmacie et envoie le lien d'activation au proprietaire.
    public PharmacieResponse validatePharmacy(Long id) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        if (pharmacie.getStatut() != StatutPharmacie.EN_ATTENTE) {
            throw new RuntimeException("Seules les demandes en attente peuvent Ãªtre approuvÃ©es");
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

    // Cette mÃ©thode refuse une pharmacie en attente.
    // Elle conserve le motif pour l'afficher ensuite dans l'interface admin.
    @Override
    @Transactional
// Refuse une pharmacie en attente et envoie le motif de refus.
    public PharmacieResponse rejectPharmacy(Long id, String motif) {
        Pharmacie pharmacie = pharmacieRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Pharmacie introuvable avec l'id : " + id)
                );

        if (pharmacie.getStatut() != StatutPharmacie.EN_ATTENTE) {
            throw new RuntimeException("Seules les demandes en attente peuvent Ãªtre refusÃ©es");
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

    // Cette mÃ©thode construit le lien frontend contenant le token signÃ©.
    // Elle prÃ©pare l'URL qui sera envoyÃ©e par email au pharmacien.
    private String buildActivationLink(String token) {
        return frontendActivationUrl + "?token=" +
                URLEncoder.encode(token, StandardCharsets.UTF_8);
    }

    // Cette mÃ©thode choisit le bon chemin de document selon le type demandÃ©.
    // Elle Ã©vite de dupliquer la logique de sÃ©lection des piÃ¨ces jointes.
    private String resolveDocumentPath(Pharmacie pharmacie, String type) {
        return switch (type.toLowerCase()) {
            case "cnopt" -> pharmacie.getCheminCnopt();
            case "autorisation" -> pharmacie.getCheminAutorisation();
            default -> throw new ResourceNotFoundException("Type de document invalide : " + type);
        };
    }

    // Cette mÃ©thode dÃ©tecte le type MIME du document.
    // Elle permet de servir correctement les pdf et les images cÃ´tÃ© navigateur.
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
}
